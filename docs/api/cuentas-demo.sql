-- Solo para la base de identidad de una ejecución local desechable.
-- Copiar con docker compose cp docs/api/cuentas-demo.sql db-identidad:/tmp/cuentas-demo.sql
-- Ejecutar con docker compose exec db-identidad psql -v ON_ERROR_STOP=1
--   -U <DB_IDENTIDAD_USER> -d <DB_IDENTIDAD_NAME> -f /tmp/cuentas-demo.sql
-- Escribir contraseñas exclusivas de prueba. Para repetir, elegir un nuevo usuario postulante.
\prompt 'Usuario POSTULANTE: ' postulante
\prompt 'Clave POSTULANTE (entrada visible): ' clave_postulante
\prompt 'Usuario EVALUADOR: ' evaluador
\prompt 'Clave EVALUADOR (entrada visible): ' clave_evaluador

BEGIN;
CREATE EXTENSION IF NOT EXISTS pgcrypto;

INSERT INTO usuarios (id, usuario, clave_hash, rol, activo, creado_en)
VALUES
  (gen_random_uuid(), :'postulante', crypt(:'clave_postulante', gen_salt('bf', 10)), 'POSTULANTE', true, now()),
  (gen_random_uuid(), :'evaluador', crypt(:'clave_evaluador', gen_salt('bf', 10)), 'EVALUADOR', true, now());

COMMIT;
