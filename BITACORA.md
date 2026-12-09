### 2026-12-08 · Diego Giraldo

- Integrantes presentes: Diego Giraldo.
- Commit(s):
  - 181188b — Implementa Java 25, Maven y empaquetado.
  - edc5549 — Implementa la API de postulaciones con JWT y PostgreSQL.
- **Qué se hizo**: Configuré Maven para compilar con Java 25 y empaquetar el servicio como `app.jar`. Implementé las operaciones para crear una postulación con su hoja de vida en PDF, consultarla y cambiar su estado. También incorporé la validación de JWT por rol, el endpoint `/health` y la configuración y migración de PostgreSQL.
- **Problema encontrado**: Las clases Java, la configuración y la migración quedaron directamente en `src/postulaciones/`. Maven espera las clases en `src/main/java/` y los recursos en `src/main/resources/`, a partir de la ubicación del `pom.xml`.
- **Solución y comprobación**: El empaquetado de la revisión publicada se comprobó con `mvn -B package` y falló con `Unable to find main class`. La reubicación de los archivos quedó pendiente en los commits del día.
- **Tiempo dedicado**: 1 Hora
