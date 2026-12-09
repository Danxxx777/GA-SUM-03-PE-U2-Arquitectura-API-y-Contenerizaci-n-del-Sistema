# B1 - Plan de comparación de imágenes

## Base de trabajo

El sistema de referencia es SSDC (Sistema de Selección Docente y Convocatorias):
https://github.com/Johnst2000/pfc-ssdc-distribuido

El bloque B1 se realizará sobre `ms-postulaciones` del SSDC. El contrato de referencia de John define `POST /api/v1/postulaciones`, `GET /api/v1/postulaciones/{id}` y `PUT /api/v1/postulaciones/{id}/estado` para crear, consultar y actualizar el estado de una postulación.

## Alcance

- Preparar Dockerfile multietapa, variante de una etapa y .dockerignore.
- Automatizar las mediciones de B1 y conservar los CSV originales.
- Documentar las decisiones de construcción, el protocolo y el análisis de resultados.

El diseño multietapa responderá a las dependencias y al empaquetado reales del servicio. La reducción de tamaño se comprobará mediante mediciones.

## Decisiones pendientes

- Usar `src/postulaciones/` como ubicación propuesta para el código y contexto de construcción. Confirmar con el bloque 1 la versión del lenguaje y los comandos de construcción y arranque.
- Acordar puerto, variables de entorno y ruta de salud con los responsables del API y Compose.
- Definir contexto de construcción, imágenes oficiales con versión fija y usuario no root.
- Formular la hipótesis antes de medir.
- Fijar modificación de código, preparación de caché, orden de ejecución y timeout de arranque.

## Mediciones

Compararé una etapa y multietapa con al menos tres repeticiones por condición:

1. Tamaño de imagen, en bytes.
2. Tiempo de construcción sin caché, en segundos.
3. Tiempo de reconstrucción con caché tras modificar una línea de código, en segundos.
4. Tiempo de arranque hasta el estado healthy de Docker, en segundos.

Ambas variantes usarán el mismo código, configuración, recursos y criterio de salud. Prepararé las imágenes base antes de medir para separar el tiempo de descarga. Restauraré el cambio controlado entre repeticiones.

Para la prueba con caché, prepararé cada variante con una compilación previa y aplicaré el mismo cambio de código. Para el arranque, usaré el mismo intervalo y timeout de la sonda en ambas variantes, porque el momento en que Docker informa el estado healthy depende también de la frecuencia de la comprobación.

## Registro de datos

Registraré sistema operativo, CPU, RAM, recursos de Docker, versiones de herramientas y condiciones de ejecución. Cada observación identificará revisión del código, variante, repetición y fecha con zona horaria.

Formato propuesto para coordinar con el responsable del análisis:

`run_id,timestamp_iso8601,commit,variant,repetition,metric,value,unit,status`

- variant: single o multi.
- metric: image_size, build_no_cache, build_cached_change o startup_healthy.
- unit: bytes o seconds.
- status: ok, error o timeout. Los fallos tendrán valor vacío y un registro con la causa.

Conservaré los CSV sin edición manual en /data/. El script de /analysis/ generará tablas y gráficos. Al cerrar las mediciones, el equipo generará SHA256SUMS.

## Criterio de cierre

B1 estará completo cuando ambas imágenes funcionen, estén las repeticiones exigidas y los resultados puedan regenerarse desde los datos originales. Las conclusiones incluirán cifras medidas y las limitaciones del experimento.

Estado actual: preparación del protocolo y del .dockerignore. Sin mediciones realizadas.

