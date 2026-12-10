package ec.uteq.ssdc.convocatorias;

/** Forma de la convocatoria en la API (contrato, seccion 8). */
public record ConvocatoriaDto(Long id, String titulo, String estado) {

    public static ConvocatoriaDto de(Convocatoria c) {
        return new ConvocatoriaDto(c.getId(), c.getTitulo(), c.getEstado());
    }
}
