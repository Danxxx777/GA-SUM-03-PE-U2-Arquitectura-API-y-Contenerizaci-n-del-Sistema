-- Tabla minima de db-convocatorias (contrato, seccion 8).
CREATE TABLE convocatorias (
    id           BIGSERIAL PRIMARY KEY,
    titulo       VARCHAR(200) NOT NULL,
    estado       VARCHAR(20)  NOT NULL CHECK (estado IN ('borrador', 'publicada')),
    publicada_en TIMESTAMP WITH TIME ZONE
);

-- Las dos convocatorias de ejemplo del esqueleto de E1, en borrador.
INSERT INTO convocatorias (titulo, estado) VALUES
    ('Convocatoria de ejemplo - Software', 'borrador'),
    ('Convocatoria de ejemplo - Redes', 'borrador');
