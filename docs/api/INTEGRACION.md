# Bloque 1 · Postulaciones SSDC

La práctica implementa tres operaciones del [contrato FORM-TL-03 de John Silva](https://github.com/Johnst2000/pfc-ssdc-distribuido/blob/245f99f4714fcf14fcb1d5c4af8023002b27a3ab/docs/john-silva/api/openapi.yaml). La copia de `openapi.yaml` conserva las cinco operaciones originales. El listado y la consulta del historial quedan fuera de esta práctica. El servicio sí registra los cambios en PostgreSQL.

| Operación | Resultado | Regla |
| --- | --- | --- |
| `POST /api/v1/postulaciones` | `201`, `Postulacion` y `Location` | POSTULANTE, formulario multipart con PDF hasta 5 MiB y convocatoria publicada |
| `GET /api/v1/postulaciones/{id}` | `200`, `Postulacion` | POSTULANTE solo puede leer sus registros. EVALUADOR, REVISOR y ADMINISTRADOR pueden consultar |
| `PUT /api/v1/postulaciones/{id}/estado` | `200`, `Postulacion` | EVALUADOR, solo permite avanzar al estado siguiente |
| `GET /health` (interno) | `200` o `503` | Comprueba PostgreSQL con `SELECT 1` |
| `GET /archivos/postulaciones/{id}` | PDF temporal | Valida la firma y el vencimiento de la URL devuelta en `hojaDeVida` |

Las tres operaciones devuelven errores `application/problem+json`. Los errores de campos incluyen `errores[]`. El servicio verifica RS256, emisor, expiración, sujeto UUID y rol usando la clave pública de identidad. El límite `429` lo aplica el gateway del SSDC. Ante una dependencia caída se devuelve `503` con `Retry-After`. Se registra el historial en la misma transacción que la escritura. Esta implementación conserva el PDF en PostgreSQL y no publica eventos RabbitMQ de postulaciones.

## Integración con los bloques 2 a 4

- **Byron.** Contexto de construcción `src/postulaciones/`, Java 25, Spring Boot 4.1.3, Maven. `mvn -B package` produce `target/app.jar`. Ejecutar `java -jar app.jar`. Sonda interna `wget -q -O /dev/null http://127.0.0.1:8004/health`.
- **John.** Instancia propia de PostgreSQL 16 con volumen y nombre de servicio `db-postulaciones`. Esperar su estado saludable antes de iniciar la API. Flyway crea el esquema. Pasar `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` y `DB_PASSWORD` desde el Compose. Al caer la base, verificar el GET autenticado directamente y la sonda interna para observar el comportamiento del servicio. Configurar `POSTULACIONES_URL=http://postulaciones:8004` y `SPRING_SERVLET_MULTIPART_ENABLED=false` **en el gateway** para que reenvíe el formulario como bytes. Mantener multipart activo en postulaciones.
- **Coronel.** Todas las réplicas comparten la base y el mismo `ARCHIVOS_SECRETO`. Mantener forwarded el encabezado `Authorization`. Para medir lecturas usar un identificador existente y un JWT vigente. Si la carga pasa por el gateway original, documentar el límite `LIMITE_POR_MINUTO` y configurar la misma política en ambas condiciones.

| Variable del servicio | Valor o uso |
| --- | --- |
| `PORT` | `8004` |
| `DB_HOST`, `DB_PORT` | `db-postulaciones`, `5432` |
| `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Valores del entorno del equipo |
| `IDENTIDAD_URL`, `CONVOCATORIAS_URL` | `http://identidad:8001`, `http://convocatorias:8002`; URLs internas |
| `JWT_ISSUER` | `ssdc-identidad`; igual al emisor de identidad |
| `ARCHIVOS_SECRETO` | Al menos 32 bytes aleatorios codificados en Base64; igual entre réplicas |
| `ARCHIVOS_URL` | Base accesible al cliente para `/archivos/postulaciones/**`. En la prueba local, `http://localhost:8004` |

Generar el secreto local en PowerShell 7 con `[Convert]::ToBase64String([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32))`. Guardarlo en el `.env` del equipo. En la prueba local se puede publicar `127.0.0.1:8004:8004` para las descargas y la comprobación directa. Si se expone un proxy, puede publicar únicamente `/archivos/postulaciones/**` en la URL configurada.
