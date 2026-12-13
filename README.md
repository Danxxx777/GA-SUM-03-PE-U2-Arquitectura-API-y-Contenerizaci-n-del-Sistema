# GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema

Contenerización y despliegue de `ms-postulaciones` del Sistema de Selección Docente y Convocatorias (SSDC) con Docker Compose, y experimentos B1 (imágenes), B2 (resiliencia) y B3 (balanceo y escala).

## Video de la práctica

[Ver o descargar el video final (MP4, 10 min 23 s)](evidencias/video/GA-SUM-03-video-final.mp4).

## Levantar el sistema con Docker Compose

Requisitos: Docker Desktop con Compose v2 y PowerShell. Desde la raíz del repositorio:

```powershell
Copy-Item .env.example .env
docker compose up -d --build
docker compose ps
curl.exe http://localhost:8004/health
```

- `.env.example` trae valores de ejemplo que sirven para una prueba local desechable; el `.env` real nunca se sube (está en `.gitignore`).
- `docker compose ps` debe mostrar los contenedores `pe-*` en `healthy` (`pe-rabbitmq-init` termina con código 0). El primer arranque tarda varios minutos por la construcción de las imágenes.
- `/health` de postulaciones responde `{"servicio":"postulaciones","estado":"ok"}` con HTTP 200. La API se consume por el gateway en `http://localhost:8000`.
- Portainer: `https://localhost:9443`. Para detener el sistema conservando los datos: `docker compose down`; con `-v` también se borran los volúmenes.
- El diagrama de contenedores, red y volúmenes está en [docs/figuras/arquitectura.tex](docs/figuras/arquitectura.tex). El código del SSDC de CHRS y su origen están en [src/ORIGEN-SSDC.md](src/ORIGEN-SSDC.md). Contrato y demostración con Postman: [docs/api](docs/api/README.md).

## B1 - Comparación de imágenes de postulaciones

El [procedimiento de B1](experimentos/B1/README.md) explica cómo repetir las construcciones sin caché, las reconstrucciones con caché y los arranques hasta `healthy` usando `experimentos/B1/b1.ps1`.

Consulta las [mediciones](data/b1.csv), su [SHA-256](data/SHA256SUMS) y las [capturas](evidencias/B1/). Desde la raíz, ejecuta `python analysis/b1.py` para regenerar la tabla y el gráfico que carga la [sección B1 del informe](docs/b1.tex).

## B2 - Resiliencia de ms-postulaciones

El [procedimiento de B2](experimentos/B2/README.md) describe los dos escenarios: base de datos detenida y proceso del microservicio terminado desde dentro del contenedor, con cinco repeticiones cada uno. Se ejecutan con `experimentos/B2/preparar-b2.ps1` y `experimentos/B2/b2.ps1`.

Consulta las [mediciones](data/) (`data/b2-*.csv`), su [SHA-256](data/SHA256SUMS) y las [capturas](evidencias/B2/). Para comprobar los datos, desde `data/` ejecuta `sha256sum -c SHA256SUMS` (o compara con `Get-FileHash -Algorithm SHA256`). Desde la raíz, `python analysis/b2.py` regenera la tabla y las barras que carga la [sección B2 del informe](docs/b2.tex).

Hallazgo: con `docker kill` el contenedor no se reinició solo (0 de 5), pero al terminar su proceso principal desde dentro sí se recuperó en unos 5–6 s (5 de 5).

## B3 - Balanceo y escalado de postulaciones

El [procedimiento de B3](experimentos/B3/README.md) explica la configuración con Nginx, cómo ejecutar la campaña con 1 y 3 réplicas y cómo comprobar los destinos y los SHA-256. La [campaña del 12 de diciembre](data/b3/b3-20261212-144910/) completó tres corridas por condición, con 500 solicitudes y 20 clientes simultáneos en cada una. Las 3.000 solicitudes devolvieron HTTP 200.

Desde la raíz, `python analysis/b3.py data/b3/b3-20261212-144910 --registrar-hashes` regenera la [tabla y el gráfico de B3](docs/figuras/b3-resultados.tex). Consulta también la [discusión del informe](docs/b3.tex), las [sumas SHA-256](data/SHA256SUMS), el [registro de ejecución](evidencias/B3/ejecucion-b3-20261212-144910.txt) y la [captura del registro en PowerShell](evidencias/B3/01-campana-b3-khrizzcoronel.png). Los CSV de B1 y B2 se conservan en [data](data/).

## Compilar el informe

Instalar pdfLaTeX, Biber y los paquetes LaTeX `babel` con español, `hyperref`, `tikz`, `biblatex` y `biblatex-ieee`. Compilar desde el directorio del [archivo principal](docs/informe/bloque-1/bloque-1.tex):

```powershell
cd docs/informe/bloque-1
pdflatex bloque-1.tex
biber bloque-1
pdflatex bloque-1.tex
pdflatex bloque-1.tex
```
