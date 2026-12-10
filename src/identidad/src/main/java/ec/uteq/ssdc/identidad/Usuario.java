package ec.uteq.ssdc.identidad;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String usuario;

    @Column(name = "clave_hash", nullable = false, length = 100)
    private String claveHash;

    @Column(nullable = false, length = 20)
    private String rol;

    @Column(nullable = false)
    private boolean activo;

    @Column(name = "creado_en", nullable = false)
    private OffsetDateTime creadoEn;

    protected Usuario() {
    }

    public Usuario(String usuario, String claveHash, String rol) {
        this.id = UUID.randomUUID();
        this.usuario = usuario;
        this.claveHash = claveHash;
        this.rol = rol;
        this.activo = true;
        this.creadoEn = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public String getUsuario() { return usuario; }
    public String getClaveHash() { return claveHash; }
    public String getRol() { return rol; }
    public boolean isActivo() { return activo; }
}
