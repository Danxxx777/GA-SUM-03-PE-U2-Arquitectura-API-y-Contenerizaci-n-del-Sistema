CREATE TABLE postulaciones (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    convocatoria_id bigint NOT NULL,
    postulante_id uuid NOT NULL,
    nombre_completo varchar(120) NOT NULL,
    correo varchar(120) NOT NULL,
    titulo varchar(150) NOT NULL,
    anios integer NOT NULL CHECK (anios BETWEEN 0 AND 60),
    estado varchar(30) NOT NULL,
    fecha_envio timestamptz NOT NULL DEFAULT now(),
    nombre_archivo text NOT NULL,
    archivo bytea NOT NULL CHECK (octet_length(archivo) BETWEEN 1 AND 5242880),
    UNIQUE (convocatoria_id, postulante_id)
);

CREATE TABLE postulacion_historial (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    postulacion_id bigint NOT NULL REFERENCES postulaciones(id),
    estado_anterior varchar(30),
    estado varchar(30) NOT NULL,
    responsable_id uuid NOT NULL,
    motivo varchar(300),
    fecha timestamptz NOT NULL DEFAULT now()
);
