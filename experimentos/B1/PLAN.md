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

## Construcción y arranque

- El contexto es `src/postulaciones/`. El POM configura Java 25 y el nombre `app`. Una vez corregida la estructura Maven, comprobar `mvn -B package` y el arranque con `java -jar target/app.jar`.
- La configuración fija el puerto predeterminado en `8004` y el código expone `GET /health`. Usar los mismos ajustes de base de datos y de salud en las dos imágenes.
- Diego registró que el empaquetado falla en un clon limpio. Desde el directorio del POM, Maven espera las clases en `src/main/java/` y la configuración y migración en `src/main/resources/`. Validar el empaquetado después de que se publique la corrección.
- Fijar las versiones de las imágenes oficiales y ejecutar ambas variantes con un usuario sin privilegios. La imagen de una etapa conserva Maven y el JDK. La multietapa copia el JAR a la imagen de ejecución.

## Hipótesis de trabajo para B1

Espero que la imagen multietapa pese menos porque para ejecutar el servicio basta con el JRE y el JAR. También espero que, al cambiar una línea de Java, las dos imágenes se reconstruyan más rápido con caché porque Docker puede reutilizar las dependencias. Los tiempos hasta `healthy` deberían ser parecidos porque las dos imágenes arrancan el mismo servicio y usan la misma sonda.

## Decisiones experimentales pendientes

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

Las mediciones del 9 de diciembre se transcribieron de la salida de PowerShell a [data/b1.csv](../../data/b1.csv). La columna de hora quedó vacía porque el cronómetro mostró la duración, pero no guardó la hora exacta de cada corrida. El commit identifica la revisión base. Para las reconstrucciones con caché se cambió un comentario temporal en `Aplicacion.java`.

