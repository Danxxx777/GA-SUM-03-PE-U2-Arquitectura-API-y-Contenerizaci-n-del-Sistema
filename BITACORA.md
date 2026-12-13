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
  - [181188b](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/181188b) — Implementa Java 25, Maven y empaquetado.
  - [edc5549](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/edc5549) — Implementa la API de postulaciones con JWT y PostgreSQL.
- **Qué se hizo**: Configuré Maven para compilar con Java 25 y empaquetar el servicio como `app.jar`. Implementé las operaciones para crear una postulación con su hoja de vida en PDF, consultarla y cambiar su estado. También incorporé la validación de JWT por rol, el endpoint `/health` y la configuración y migración de PostgreSQL.
- **Problema encontrado**: Las clases Java, la configuración y la migración quedaron directamente en `src/postulaciones/`. Maven espera las clases en `src/main/java/` y los recursos en `src/main/resources/`, a partir de la ubicación del `pom.xml`.
- **Solución y comprobación**: El empaquetado de la revisión publicada se comprobó con `mvn -B package` y falló con `Unable to find main class`. La reubicación de los archivos quedó pendiente en los commits del día.
- **Tiempo dedicado**: 1 hora.

### 2026-12-09 · Diego Giraldo

- Integrantes presentes: Diego Giraldo.
- Commit(s):
  - [1e02abd](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/1e02abd) — Create .gitkeep.
  - [4d6fe62](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/4d6fe62) — Agrega la colección Postman y las pruebas del flujo de postulaciones.
  - [f1ab705](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/f1ab705) — Delete docs/api/.gitkeep.
  - [866001b](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/866001b) — Indicaciones para repetir la demostración con cuentas y datos de prueba.
- **Qué se hizo**: Publiqué la colección de Postman, el entorno de prueba, el PDF ficticio y el script para crear cuentas con los roles POSTULANTE y EVALUADOR. Documenté cómo configurar el entorno y ejecutar la colección para repetir la demostración.
- **Problema encontrado**: El clon limpio seguía fallando al empaquetar el servicio porque las clases y los recursos estaban fuera de las rutas que espera Maven. La guía enlazaba a `INTEGRACION.md`, que todavía no estaba publicado.
- **Solución y comprobación**: En una copia temporal se reubicaron las clases y los recursos, se levantó el servicio en Docker y se ejecutó la colección publicada. Newman completó 12 solicitudes y aprobó las 44 comprobaciones, incluido el rechazo de acceso sin JWT. La corrección de rutas quedó pendiente de publicar.
- **Tiempo dedicado**: 1 hora y 30 minutos.

### 2026-12-09 - Byron Daniel Loor Mendoza

- **Integrante con avance registrado:** Byron Daniel Loor Mendoza.
- **Trabajo realizado:** preparé los dos Dockerfiles de postulaciones. Comprobé que Docker respondía en PowerShell, descargué las imágenes base y probé las dos construcciones.
- **Problema encontrado:** las dos pruebas fallaron en `COPY src/ ./src/`. Los archivos del servicio están junto al `pom.xml` y Docker no encuentra la carpeta `src/`.
- **Mediciones:** después de recibir la corrección de Maven, construí y probé las dos imágenes. Hice tres repeticiones por variante para medir tamaño, construcción sin caché, reconstrucción tras cambiar una línea y arranque hasta `healthy`. Los resultados quedaron en [data/b1.csv](data/b1.csv).

2026-12-09 · Diego Giraldo

- Integrantes presentes: Diego Giraldo.
- Commit(s):
  - [1e02abd](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/1e02abd) — Create .gitkeep.
  - [4d6fe62](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/4d6fe62) — Agrega la colección Postman y las pruebas del flujo de postulaciones.
  - [f1ab705](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/f1ab705) — Delete docs/api/.gitkeep.
  - [866001b](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/866001b) — Indicaciones para repetir la demostración con cuentas y datos de prueba.
  - [2ca1677](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/2ca1677) — Reubica cinco clases de la API en `src/main/java/`.
  - [79c0e17](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/79c0e17) — Reubica `Problemas.java` en el paquete de postulaciones.
  - [bb55cf8](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/bb55cf8) — Ubica `application.properties` en `src/main/resources/`.
  - [840ea2b](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/840ea2b) — Ubica la migración de Flyway en `src/main/resources/db/migration/`.
  - [2b850ec](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/2b850ec) — Publica el contrato `docs/api/openapi.yaml`.
  - [7d2beb5](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/7d2beb5) — Publica la guía `docs/api/INTEGRACION.md`.
- **Qué se hizo**: Publiqué la colección de Postman, el entorno de prueba, el PDF ficticio y el script para crear cuentas con los roles POSTULANTE y EVALUADOR. Documenté la demostración, corregí las rutas de las clases Java y de los recursos de Maven, y publiqué el contrato OpenAPI y la guía de integración para el equipo.
- **Problema encontrado**: El directorio que copiaban los Dockerfiles de B1 faltaba en la revisión inicial. Tras reubicar las clases, Maven compilaba, pero la configuración y la migración seguían fuera de `src/main/resources/` y quedaban excluidas de los JAR. El README de la API también enlazaba a una guía que todavía faltaba.
- **Solución y comprobación**: Coloqué las clases bajo `src/main/java/` y moví la configuración y la migración a `src/main/resources/`. En un clon limpio se construyeron ambos Dockerfiles y se comprobó que sus JAR contienen `application.properties` y `V1__postulaciones.sql`. Se validó el contrato OpenAPI y se comprobó el enlace a la guía. En la verificación previa con un Compose temporal, Newman completó 12 solicitudes y aprobó 44 comprobaciones. La ejecución con el Compose publicado queda pendiente porque el clon aún no contiene el contexto de construcción del gateway.
- **Tiempo dedicado**: 1 hora y 30 minutos registrados para el trabajo de Postman. Tiempo adicional de la corrección pendiente de registrar.

### 2026-12-09 · John Silva

- Integrantes presentes: John Silva.
- Commit(s):
  - [f425fd3](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/f425fd3) — .gitignore para excluir el .env y .gitattributes para unificar los saltos de línea.
  - [d630eb5](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/d630eb5) — docker-compose.yml con postulaciones, su base con volumen, Portainer y el SSDC, y el .env.example.
  - [2dd44d3](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/2dd44d3) — script del experimento B2 con los escenarios de base detenida y microservicio caído.
  - [e125222](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/e125222) — identidad, convocatorias, notificaciones y gateway del SSDC de CHRS, con su origen documentado.
- **Qué se hizo**: Armé el docker-compose.yml con la base de postulaciones y su volumen, la red, los healthchecks, el arranque condicionado y Portainer. Levanté el sistema completo y comprobé que todos los contenedores quedaron saludables. Incorporé el código de identidad, convocatorias, notificaciones y gateway del SSDC de CHRS y dejé su origen en src/ORIGEN-SSDC.md. Escribí el script de B2 y medí los dos escenarios con 5 repeticiones cada uno: con la base detenida la API respondió 503 en todas y los datos persistieron; al terminar el proceso del microservicio desde dentro del contenedor, Docker lo reinició solo en unos 5 segundos.
- **Problema encontrado**: Compose no podía construir las imágenes usando el repositorio de CHRS como contexto remoto, por lo que copié el código a src/. Después, `docker kill` no activó el reinicio automático (0 de 5 veces), por lo que provoqué la caída con `docker exec` y conservé esa prueba como hallazgo. El POST por el gateway devolvía 422 porque faltaba SPRING_SERVLET_MULTIPART_ENABLED=false, que describe INTEGRACION.md.
- **Solución y comprobación**: Con el ajuste del gateway, el POST por el gateway ya llega bien (409 al repetir una postulación existente). El ajuste del Compose y los CSV de B2 los subiré en los próximos días.
- **Herramientas**: Usé Claude (Anthropic, Sonnet 5.5) para redactar el borrador del docker-compose.yml, el .env.example y los scripts de B2, y para guiarme en el diagnóstico de los fallos. Yo ejecuté cada comando, comprobé los resultados en mi equipo y las mediciones son reales.
- **Tiempo dedicado**: unas 3 horas.

### 2026-12-10 · John Silva

- Integrantes presentes: John Silva.
- Commit(s):
  - [1992efc](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/1992efc) — gateway configurado para reenviar el multipart y ARCHIVOS_URL apuntando al puerto 8004, según INTEGRACION.md.
  - [7840ae9](https://github.com/Danxxx677/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/7840ae9) — scripts de B2 ajustados: el POST pasa por el gateway, se registra el GET directo y los CSV se escriben en data.
- **Qué se hizo**: Revisé la guía INTEGRACION.md que Diego publicó y apliqué en el Compose lo que pedía para el gateway. Repetí el escenario de la base detenida con el POST por el gateway y un GET directo al microservicio, para separar si el dato persistía de si el gateway lo dejaba pasar. Guardé las capturas de la ejecución en evidencias/B2 y los CSV en data, con sus sumas SHA-256. Escribí el script de análisis de B2 y redacté mi sección del informe con el método, los resultados y los límites. Preparé también el diagrama de la arquitectura desplegada con contenedores, red y volúmenes. Estos últimos archivos los tengo en mi equipo y los subiré en commits aparte.
- **Problema encontrado**: En las primeras corridas del escenario de la base detenida, el dato parecía no persistir. La causa fue que lo consultaba a través del gateway, cuyo circuito se abre cuando el microservicio falla, y no un fallo de los datos. Además, el hallazgo de `docker kill` (0 de 5 reinicios) tuvo que repetirse con 5 repeticiones de control para confirmarlo.
- **Solución y comprobación**: Pasé la comprobación de persistencia a un GET directo al puerto 8004 y añadí el tiempo en que el gateway vuelve a responder. Conservé las corridas anteriores como archivos aparte, sin editarlas. Comprobé que las sumas de data/SHA256SUMS coinciden con los CSV y que el análisis genera la misma tabla al ejecutarlo de nuevo.
- **Herramientas**: Usé Claude (Anthropic, Sonnet 5.5) para redactar el borrador del docker-compose.yml, el .env.example, los scripts de B2 y el script de análisis, y para guiarme en el diagnóstico de los fallos. Yo ejecuté cada comando, comprobé los resultados en mi equipo y las mediciones son reales. Los párrafos del informe los escribí yo.

### 2026-12-10 · Diego Giraldo

- Integrantes presentes: Diego Giraldo.
- Commit(s):
  - [05151ca](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/05151ca) — Publica la sección de aportes, con los commits y la declaración de IA debajo de cada integrante.
  - [0557b44](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/0557b44) — Publica la carátula con los nombres completos del equipo.
  - [756c822](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/756c822) — Publica la sección técnica de la API.
  - [e9aee53](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/e9aee53) — Publica el archivo principal del bloque.
  - [00dbc0c](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/00dbc0c) — Publica las referencias bibliográficas.
  - [6397932](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/6397932) — Publica el README del bloque con los pasos de compilación.
  - [dcd0a16](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/dcd0a16) — Publica la guía general del proyecto.
  - [647b115](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/647b115) — Renombra el archivo principal a `bloque-1.tex`.
  - [549d35e](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/549d35e) — Renombra la bibliografía a `bloque-1-fuentes.bib`.
- **Qué se hizo**: Documenté la correspondencia entre el contrato OpenAPI y la implementación de postulaciones, la validación JWT y las pruebas con Postman. Publiqué la carátula y organicé la sección de aportes para que cada integrante tenga sus commits y su declaración de uso de IA en el mismo apartado.
- **Problema encontrado**: El archivo principal se publicó como `bloque-1` y la bibliografía como `bloque-1-fuentes.tex`, aunque el README indica `bloque-1.tex` y `bloque-1-fuentes.bib`. La guía general quedó en `docs/README.md` con enlaces relativos a la raíz del repositorio.
- **Solución y comprobación**: Corregí los nombres del archivo principal y de la bibliografía en `main`. En un clon limpio, pdfLaTeX generó el PDF del bloque 1 de 5 páginas sin citas indefinidas, usando la bibliografía generada previamente. Quedó pendiente ejecutar Biber desde cero y mover la guía general a la raíz o ajustar sus enlaces relativos.
- **Tiempo dedicado**: 1 hora y 30 minutos.

### 2026-12-11 · Diego Giraldo

- Integrantes presentes: Diego Giraldo.
- Commit(s):
  - [ff60f72](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/ff60f721626374ae38c58b33886eff5dd1b5df86) — Agrega evidencia de las pruebas de Postman ejecutadas con Newman.
- **Qué se hizo**: Levanté el entorno con Docker Compose y ejecuté la colección completa de Postman con Newman desde Windows PowerShell. Subí la captura con mi usuario, el nombre del equipo, la fecha, la hora y la revisión probada.
- **Problema encontrado**: El lanzador inicial requería PowerShell 7, pero en mi equipo estaba disponible Windows PowerShell 5.1 y el comando `pwsh` no se reconocía.
- **Solución y comprobación**: Usé el lanzador adaptado a PowerShell 5.1. Newman completó 12 solicitudes y aprobó 44 comprobaciones sin fallos, incluido el rechazo esperado de la solicitud sin JWT (`401`).
- **Tiempo dedicado**: 30 minutos.

### 2026-12-11 · John Silva

- Integrantes presentes: John Silva.
- Commit(s):
  - [a839a80](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/a839a80) — sección B2 del informe con el método, los resultados, los límites y la declaración de IA.
  - [0215e7e](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/0215e7e) — diagrama de la arquitectura desplegada con contenedores, red y volúmenes.
  - [951c8fb](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/951c8fb) — CSV originales de B2 con sus sumas SHA-256, las capturas y el ajuste de .gitattributes.
- **Qué se hizo**: Corregí mi sección del informe para que compilara desde la carpeta del bloque 1 e incorporé la referencia de B2 que subió Byron. Generé el diagrama de contenedores, red y volúmenes y lo comparé con el docker-compose.yml. Preparé los seis CSV de B2 con sus sumas SHA-256 y las ocho capturas para subirlos. Completé mi declaración de IA en el informe y mi parte del README.
- **Problema encontrado**: Al preparar los CSV para el commit, Git avisó de que cambiaría sus saltos de línea (CRLF a LF) por la regla `* text=auto eol=lf` de mi .gitattributes. Las sumas de SHA256SUMS corresponden a los archivos originales, así que en un clon limpio la verificación habría fallado en los seis archivos de B2.
- **Solución y comprobación**: Añadí `*.csv -text` al .gitattributes para que Git guarde los CSV tal como están, sin editar ninguna medición. Comprobé que el contenido preparado de cada CSV tiene el hash de SHA256SUMS.
- **Herramientas**: Usé Claude (Anthropic, Sonnet 5.5) como apoyo para revisar mi sección contra los CSV, ajustar las rutas del LaTeX y diagnosticar el problema de los saltos de línea. También me ayudó a revisar la redacción de mi parte del README y de la declaración. Yo ejecuté los comandos, comprobé los resultados y subí los commits.

### 2026-12-12 · Khriz Coronel (`khrizzcoronel`)

- **Responsabilidad**: Configuración del balanceo, escalado y experimento B3.
- **Commits de implementación**: [681dfb5](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/681dfb5) y [8ebc5da](https://github.com/Danxxx777/GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema/commit/8ebc5da).
- **Qué se hizo**: Khriz habilitó el entorno local de Docker Desktop. Con asistencia de ChatGPT/Codex se compiló y arrancó el despliegue B3, se creó una postulación de prueba y se ejecutaron las seis corridas reales en su equipo, de 14:49 a 14:50 (hora de Ecuador). Cada corrida tuvo 500 GET y 20 clientes simultáneos.
- **Problema y comprobación**: Antes de habilitar Docker y WSL no era posible ejecutar la campaña. Con el motor disponible, las 3.000 solicitudes obtuvieron HTTP 200 y Nginx repartió 166 o 167 respuestas a cada réplica en cada corrida de tres. Se verificaron las sumas de los CSV y se regeneró la [figura B3](docs/figuras/b3-resultados.tex).
- **Evidencia**: [CSV de la campaña](data/b3/b3-20261212-144910/), [registro de ejecución](evidencias/B3/ejecucion-b3-20261212-144910.txt) y [captura personal de Khriz](evidencias/B3/01-campana-b3-khrizzcoronel.png), tomada en PowerShell al consultar el registro real en su equipo.
