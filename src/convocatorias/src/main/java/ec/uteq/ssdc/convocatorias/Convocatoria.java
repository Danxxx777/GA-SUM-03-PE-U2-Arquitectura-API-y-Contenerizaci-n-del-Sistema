package ec.uteq.ssdc.convocatorias;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "convocatorias")
public class Convocatoria {

    public static final String BORRADOR = "borrador";
    public static final String PUBLICADA = "publicada";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, length = 20)
    private String estado;

    @Column(name = "publicada_en")
    private OffsetDateTime publicadaEn;

    protected Convocatoria() {
    }

    public Convocatoria(String titulo) {
        this.titulo = titulo;
        this.estado = BORRADOR;
    }

    public boolean estaPublicada() {
        return PUBLICADA.equals(estado);
    }

    public void marcarPublicada(OffsetDateTime cuando) {
        this.estado = PUBLICADA;
        this.publicadaEn = cuando;
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getEstado() { return estado; }
    public OffsetDateTime getPublicadaEn() { return publicadaEn; }
}
