# Bitácora de GA-SUM-03

## 7 de diciembre de 2026

- **Integrante con avance registrado:** Byron Daniel Loor Mendoza.
- **Trabajo realizado:** preparación del plan de B1 con las métricas, las repeticiones y el formato propuesto del CSV. Se añadió un `.dockerignore` para el servicio considerado en ese momento.
- **Problema tratado:** el servicio para la práctica aún estaba por decidir. El plan quedó preparado con una base provisional.
- **Evidencia:** [`0660fc3`](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/0660fc3).

## 8 de diciembre de 2026

- **Integrante con avance registrado:** Byron Daniel Loor Mendoza.
- **Trabajo realizado:** actualización del plan de B1 para `ms-postulaciones` y traslado del `.dockerignore` a `src/postulaciones/`.
- **Problema resuelto:** se definió una base para el servicio. El contrato de postulaciones contempla crear, consultar por ID y actualizar el estado.
- **Estado:** quedan por acordar el comando de construcción y arranque, el puerto y la ruta de salud. Todavía no hay mediciones de B1.
- **Evidencia:** [`b10d9d6`](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/b10d9d6).

### 2026-12-08 · Diego Giraldo

- Integrantes presentes: Diego Giraldo.
- Commit(s):
  - 181188b — Implementa Java 25, Maven y empaquetado.
  - edc5549 — Implementa la API de postulaciones con JWT y PostgreSQL.
- **Qué se hizo**: Configuré Maven para compilar con Java 25 y empaquetar el servicio como `app.jar`. Implementé las operaciones para crear una postulación con su hoja de vida en PDF, consultarla y cambiar su estado. También incorporé la validación de JWT por rol, el endpoint `/health` y la configuración y migración de PostgreSQL.
- **Problema encontrado**: Las clases Java, la configuración y la migración quedaron directamente en `src/postulaciones/`. Maven espera las clases en `src/main/java/` y los recursos en `src/main/resources/`, a partir de la ubicación del `pom.xml`.
- **Solución y comprobación**: El empaquetado de la revisión publicada se comprobó con `mvn -B package` y falló con `Unable to find main class`. La reubicación de los archivos quedó pendiente en los commits del día.
- **Tiempo dedicado**: 1 Hora
