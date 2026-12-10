-- Tablas minimas de db-identidad (seccion 5 del contrato).
CREATE TABLE usuarios (
    id          UUID PRIMARY KEY,
    usuario     VARCHAR(100) NOT NULL UNIQUE,
    clave_hash  VARCHAR(100) NOT NULL,
    rol         VARCHAR(20)  NOT NULL
        CHECK (rol IN ('ADMINISTRADOR', 'REVISOR', 'EVALUADOR', 'POSTULANTE')),
    activo      BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en   TIMESTAMPTZ  NOT NULL
);

-- Del refresh solo se guarda su hash SHA-256 (64 caracteres hexadecimales).
CREATE TABLE refresh_tokens (
    jti         UUID PRIMARY KEY,
    usuario_id  UUID        NOT NULL REFERENCES usuarios (id),
    hash        VARCHAR(64) NOT NULL,
    expira_en   TIMESTAMPTZ NOT NULL,
    revocado    BOOLEAN     NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_refresh_tokens_usuario ON refresh_tokens (usuario_id);
