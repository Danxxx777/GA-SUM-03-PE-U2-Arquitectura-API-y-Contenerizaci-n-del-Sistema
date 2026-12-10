package ec.uteq.ssdc.postulaciones;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Service
class Postulaciones {
    private static final List<String> ESTADOS = List.of(
            "recibida", "en_revision", "llamada_a_entrevista", "evaluada", "enviada_a_autoridades");
    private static final String CONSULTA = """
            SELECT id, convocatoria_id, postulante_id, nombre_completo, correo, titulo, anios,
                   estado, fecha_envio, nombre_archivo, octet_length(archivo) AS tamanio
            FROM postulaciones WHERE id = ?
            """;

    record Formulario(long convocatoriaId, String nombreCompleto, String correoContacto,
                      String tituloCuartoNivel, int aniosExperienciaDocente, String nombreArchivo, byte[] archivo) {}
    record Postulante(UUID id, String nombreCompleto, String correo) {}
    record Postulacion(long id, long convocatoriaId, Postulante postulante, String tituloCuartoNivel,
                       int aniosExperienciaDocente, String estado, Instant fechaEnvio, Archivos.HojaDeVida hojaDeVida) {}
    record Pdf(String nombre, byte[] bytes) {}
    private record Convocatoria(String estado) {}

    private final JdbcTemplate db;
    private final Archivos archivos;
    private final RestClient cliente;
    private final String convocatoriasUrl;

    Postulaciones(JdbcTemplate db, Archivos archivos, RestClient cliente,
                  @Value("${ssdc.convocatorias-url}") String convocatoriasUrl) {
        this.db = db;
        this.archivos = archivos;
        this.cliente = cliente;
        this.convocatoriasUrl = convocatoriasUrl;
    }

    void verificarConvocatoria(long id, String authorization) {
        var noDisponible = Fallo.noDisponible("No se pudo consultar el servicio convocatorias.");
        try {
            var convocatoria = cliente.get().uri(convocatoriasUrl + "/api/v1/convocatorias/{id}", id)
                    .header("Authorization", authorization).retrieve().body(Convocatoria.class);
            if (convocatoria == null || convocatoria.estado() == null) {
                throw noDisponible;
            }
            if ("publicada".equals(convocatoria.estado())) {
                return;
            }
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() != 404) {
                throw noDisponible;
            }
        } catch (RestClientException e) {
            throw noDisponible;
        }
        throw Fallo.noEncontrado("No existe una convocatoria publicada con id " + id + ".");
    }

    @Transactional
    Postulacion crear(Formulario form, Acceso.Usuario usuario) {
        long id;
        try {
            id = db.queryForObject("""
                    INSERT INTO postulaciones (convocatoria_id, postulante_id, nombre_completo,
                        correo, titulo, anios, estado, nombre_archivo, archivo)
                    VALUES (?, ?, ?, ?, ?, ?, 'recibida', ?, ?) RETURNING id
                    """, Long.class, form.convocatoriaId(), usuario.id(), form.nombreCompleto(),
                    form.correoContacto(), form.tituloCuartoNivel(), form.aniosExperienciaDocente(),
                    form.nombreArchivo(), form.archivo());
        } catch (DuplicateKeyException e) {
            throw new Fallo(409, "postulacion-duplicada", "Postulación duplicada",
                    "Ya existe una postulación suya en esa convocatoria.");
        }
        historial(id, null, "recibida", usuario.id(), null);
        return buscar(id);
    }

    Postulacion consultar(long id, Acceso.Usuario usuario) {
        var postulacion = buscar(id);
        if ("POSTULANTE".equals(usuario.rol()) && !postulacion.postulante().id().equals(usuario.id())) {
            throw Fallo.prohibido();
        }
        return postulacion;
    }

    @Transactional
    Postulacion cambiarEstado(long id, String nuevo, String motivo, Acceso.Usuario usuario) {
        int posicion = ESTADOS.indexOf(nuevo);
        if (posicion < 0) {
            throw Fallo.campo("estado", "debe ser un estado definido en OpenAPI");
        }
        String anterior = db.query("SELECT estado FROM postulaciones WHERE id = ? FOR UPDATE",
                (rs, fila) -> rs.getString(1), id).stream().findFirst().orElseThrow(() -> inexistente(id));
        if (posicion != ESTADOS.indexOf(anterior) + 1) {
            throw new Fallo(409, "transicion-invalida", "Transición de estado inválida",
                    "No se puede pasar de " + anterior + " a " + nuevo + ".");
        }
        db.update("UPDATE postulaciones SET estado = ? WHERE id = ?", nuevo, id);
        historial(id, anterior, nuevo, usuario.id(), motivo);
        return buscar(id);
    }

    Pdf descargar(long id) {
        return db.query("SELECT nombre_archivo, archivo FROM postulaciones WHERE id = ?",
                (rs, fila) -> new Pdf(rs.getString(1), rs.getBytes(2)), id)
                .stream().findFirst().orElseThrow(() -> inexistente(id));
    }

    private Postulacion buscar(long id) {
        return db.query(CONSULTA, this::mapear, id).stream().findFirst().orElseThrow(() -> inexistente(id));
    }

    private Postulacion mapear(ResultSet rs, int fila) throws SQLException {
        long id = rs.getLong("id");
        var persona = new Postulante(rs.getObject("postulante_id", UUID.class),
                rs.getString("nombre_completo"), rs.getString("correo"));
        return new Postulacion(id, rs.getLong("convocatoria_id"), persona, rs.getString("titulo"),
                rs.getInt("anios"), rs.getString("estado"), rs.getTimestamp("fecha_envio").toInstant(),
                archivos.enlace(id, rs.getString("nombre_archivo"), rs.getInt("tamanio")));
    }

    private void historial(long id, String anterior, String estado, UUID responsable, String motivo) {
        db.update("""
                INSERT INTO postulacion_historial (postulacion_id, estado_anterior, estado, responsable_id, motivo)
                VALUES (?, ?, ?, ?, ?)
                """, id, anterior, estado, responsable, motivo);
    }

    private static Fallo inexistente(long id) {
        return Fallo.noEncontrado("No existe la postulación " + id + ".");
    }
}
