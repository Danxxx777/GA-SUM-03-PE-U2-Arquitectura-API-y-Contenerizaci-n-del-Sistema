# GA-SUM-03-PE-U2-Arquitectura-API-y-Contenerizaci-n-del-Sistema

Contenerización y despliegue de `ms-postulaciones` del Sistema de Selección Docente y Convocatorias (SSDC) con Docker Compose, y experimentos B1 (imágenes), B2 (resiliencia) y B3 (balanceo y escala).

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
