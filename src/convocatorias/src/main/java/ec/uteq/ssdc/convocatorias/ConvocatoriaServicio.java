package ec.uteq.ssdc.convocatorias;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConvocatoriaServicio {

    private final ConvocatoriaRepository repositorio;
    private final PublicadorEventos publicador;

    public ConvocatoriaServicio(ConvocatoriaRepository repositorio, PublicadorEventos publicador) {
        this.repositorio = repositorio;
        this.publicador = publicador;
    }

    /** page empieza en 1 (contrato, seccion 8); Spring Data cuenta desde 0. */
    @Transactional(readOnly = true)
    public PaginaDto listar(int page, int size) {
        Page<Convocatoria> pagina = repositorio.findAll(PageRequest.of(page - 1, size, Sort.by("id")));
        return new PaginaDto(pagina.getContent().stream().map(ConvocatoriaDto::de).toList(),
                page, size, pagina.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ConvocatoriaDto obtener(Long id) {
        return ConvocatoriaDto.de(repositorio.findById(id).orElseThrow(() -> noEncontrada(id)));
    }

    /**
     * Publica la convocatoria y emite el evento. El evento se publica ANTES de cambiar el
     * estado: si RabbitMQ falla, el estado queda intacto y la transaccion no confirma nada.
     * Limite conocido: si el commit fallara despues de publicar, el evento ya habria salido.
     * Un patron outbox lo resolveria; queda como mejora (se documenta en la seccion 19).
     */
    @Transactional
    public ConvocatoriaDto publicar(Long id) {
        Convocatoria c = repositorio.buscarParaPublicar(id).orElseThrow(() -> noEncontrada(id));
        if (c.estaPublicada()) {
            throw new ErrorProblema(409, "ya-publicada", "Convocatoria ya publicada",
                    "La convocatoria " + id + " ya estaba publicada.");
        }
        publicador.convocatoriaPublicada(c.getId(), c.getTitulo());
        c.marcarPublicada(OffsetDateTime.now(ZoneOffset.UTC));
        return ConvocatoriaDto.de(c);
    }

    private static ErrorProblema noEncontrada(Long id) {
        return new ErrorProblema(404, "no-encontrado", "No encontrado",
                "No existe la convocatoria " + id + ".");
    }
}
