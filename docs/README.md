# GA-SUM-03 / PE-U2

Práctica de contenerización y despliegue del Sistema de Selección Docente y Convocatorias (SSDC). El microservicio de postulaciones implementa la creación con PDF, la consulta por identificador y el cambio de estado con autenticación JWT.

## Levantar el entorno local

Con Docker Desktop y Docker Compose, copiar `.env.example` a `.env` y completar los valores locales. Generar `ARCHIVOS_SECRETO` según la [guía de integración](docs/api/INTEGRACION.md). Desde la raíz, ejecutar:

```powershell
Copy-Item .env.example .env
# Completar .env con los valores locales antes de iniciar.
docker compose up -d --build
docker compose ps
Invoke-RestMethod http://localhost:8004/health
```

El gateway publica la API en `http://localhost:8000`. Para preparar los roles de prueba, publicar una convocatoria y correr la colección, consultar la [demostración con Postman](docs/api/README.md). El [contrato OpenAPI](docs/api/openapi.yaml) describe las operaciones.

## Experimentos e informe

- [B1](experimentos/B1/README.md) · procedimiento y resultados de la comparación de imágenes.
- [B2](experimentos/B2/README.md) · procedimiento para probar fallos de base de datos y recuperación del servicio.
- [Informe del bloque 1](docs/informe/bloque-1/README.md) · carátula, detalle de aportes y comandos de compilación.
- [Bitácora del equipo](BITACORA.md) · sesiones, cambios y enlaces a commits.
