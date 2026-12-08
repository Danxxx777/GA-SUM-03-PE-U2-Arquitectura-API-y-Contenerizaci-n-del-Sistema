# B1 - Plan de comparación de imágenes

## Base de trabajo

El sistema de referencia es SSDC (Sistema de Selección Docente y Convocatorias):
https://github.com/Johnst2000/ta-pfc-e1-ssdc-distribuido

Partiré del esqueleto Python de la entrega 1, con convocatorias como servicio provisional. Esa implementación usa la biblioteca estándar, expone /health y guarda datos en memoria. La selección definitiva del servicio depende del contrato de FORM-TL-03 y de la arquitectura de la entrega 2.

## Alcance

- Preparar Dockerfile multietapa, variante de una etapa y .dockerignore.
- Automatizar las mediciones de B1 y conservar los CSV originales.
- Documentar las decisiones de construcción, el protocolo y el análisis de resultados.

El diseño multietapa responderá a las dependencias y al empaquetado reales del servicio. La reducción de tamaño se comprobará mediante mediciones.

## Decisiones pendientes

- Confirmar microservicio, versión del lenguaje y comandos de construcción y arranque.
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
  