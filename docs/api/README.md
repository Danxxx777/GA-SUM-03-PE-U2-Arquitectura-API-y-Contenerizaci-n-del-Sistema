# Demostración del bloque 1

Para preparar el servicio y el gateway, consultar [Integración](INTEGRACION.md).

## Demostración con Postman

1. Levantar el Compose integrado. Confirmar `GET /health` en la API y publicar una convocatoria mediante el gateway con una cuenta ADMINISTRADOR o REVISOR. Para la convocatoria 1 usar `POST http://localhost:8000/api/v1/convocatorias/1/publicar` con el Bearer del administrador de identidad. Si ya está publicada, usarla directamente.
2. Usar cuentas de prueba de identidad con roles POSTULANTE y EVALUADOR. En un SSDC desechable donde solo existe el administrador inicial, se pueden crear con `cuentas-demo.sql` siguiendo las instrucciones del archivo.
3. Importar la colección y su entorno. Seleccionar el entorno y completar los cuatro valores locales de usuario y contraseña. Confirmar `baseUrl` y `convocatoriaId`. En la configuración de Postman, usar la raíz del repositorio como directorio de trabajo y comprobar el PDF en las dos solicitudes multipart. Si Postman indica que no encuentra el archivo, volver a seleccionar `docs/api/hoja-de-vida-demo.pdf` en ambas solicitudes.
4. Ejecutar la colección completa en Runner. El login obtiene los JWT y la creación guarda el ID para el resto de la ejecución. Para repetir, usar otra convocatoria publicada o una cuenta POSTULANTE sin registro previo para esa convocatoria. La base conserva las postulaciones y el mismo par devuelve `409`.

Para Newman, desde la raíz del repositorio, guardar las credenciales solo en una copia local del entorno fuera del repositorio y usar:

```powershell
newman run docs/api/postulaciones.postman_collection.json -e C:/ruta/privada/entorno-local.json
```

Para la evidencia personal, ejecutar la colección localmente y capturar el resultado real junto a una terminal con `whoami`, `hostname` y `Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz'`. Mantener fuera de la captura las contraseñas, tokens y URLs firmadas.

## Verificación previa

El 8 de diciembre de 2026, Newman ejecutó 12 solicitudes y aprobó 44 comprobaciones en Docker, con PostgreSQL 16 y los contenedores de identidad, convocatorias y gateway del PFC en la revisión `245f99f`. La compilación y el despliegue usaron una imagen y una configuración de verificación temporales. Repetir la corrida con el Dockerfile y el Compose definitivos del equipo.
