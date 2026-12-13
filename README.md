# GA-PE-U2 - SUM | Contenerización de postulaciones

Contenerizamos y desplegamos `ms-postulaciones` del Sistema de Selección Docente y Convocatorias (SSDC). Comparamos dos imágenes (B1), probamos la recuperación ante fallos (B2) y medimos el rendimiento con una y tres réplicas (B3).

[Ver el video de la práctica en YouTube (6 min 56 s)](https://youtu.be/hrNaHRqJDrA)

## Cómo levantamos el sistema

Usamos Docker Desktop con Docker Compose y PowerShell. Desde la raíz del repositorio:

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
docker compose up -d --build
docker compose ps
curl.exe http://localhost:8004/health
```

Para una prueba local podemos partir de los valores de `.env.example`. Guardamos las claves locales en `.env`, que Git ignora.

En el primer arranque esperamos a que Docker construya las imágenes y a que los servicios con sonda aparezcan como `healthy`. `pe-rabbitmq-init` termina con código 0 después de inicializar RabbitMQ. Confirmamos que postulaciones responde HTTP 200 con `{"servicio":"postulaciones","estado":"ok"}`.

- **API:** usamos el gateway en `http://localhost:8000). Consulta el [contrato OpenAPI](docs/api/openapi.yaml) y la [demostración con Postman](docs/api/README.md).
- **Monitoreo:** abrimos Portainer en `https://localhost:9443`.
- **Arquitectura:** consulta el [diagrama de contenedores, redes y volúmenes](docs/figuras/arquitectura.tex) y el [origen del código SSDC](src/ORIGEN-SSDC.md).

Para detener el entorno y conservar los datos usamos `docker compose down`. La opción `-v` también elimina los volúmenes.

## Cómo repetimos los experimentos

### B1 - Tamaño, construcción y arranque

Comparamos una imagen de una etapa y otra multietapa. Medimos el tamaño, la construcción sin caché, la reconstrucción con caché tras cambiar una línea y el arranque hasta `healthy`. Hicimos tres repeticiones por variante.

- [Procedimiento](experimentos/B1/README.md) y [script PowerShell](experimentos/B1/b1.ps1).
- [CSV](data/b1.csv), [capturas](evidencias/B1/) y [sección del informe](docs/b1.tex).

### B2 - Recuperación ante fallos

Detuvimos la base y provocamos la caída del microservicio en cinco repeticiones por escenario. Con `docker kill` observamos cero reinicios automáticos de cinco intentos. Al terminar el proceso principal desde dentro del contenedor, el servicio se recuperó cinco de cinco veces, en unos 5 a 6 segundos.

- [Procedimiento y scripts](experimentos/B2/README.md).
- [CSV en la carpeta de datos](data/), [capturas](evidencias/B2/) y [sección del informe](docs/b2.tex).

### B3 - Balanceo y escalado

Usamos Nginx para comparar una y tres réplicas. En cada condición hicimos tres corridas de 500 solicitudes con 20 clientes simultáneos. Las 3.000 solicitudes de la campaña devolvieron HTTP 200.

- [Procedimiento](experimentos/B3/README.md) y [datos de la campaña](data/b3/b3-20261212-144910/).
- [Registro de ejecución](evidencias/B3/ejecucion-b3-20261212-144910.txt), [captura](evidencias/B3/01-campana-b3-khrizzcoronel.png) y [sección del informe](docs/b3.tex).

## Cómo regeneramos los resultados y el informe

Con Python disponible, ejecutamos estos comandos desde la raíz para generar las tablas y los gráficos:

```powershell
python analysis/b1.py
python analysis/b2.py
python analysis/b3.py data/b3/b3-20261212-144910
```

Para verificar los CSV, comparamos sus hashes con [SHA256SUMS](data/SHA256SUMS). Podemos usar `sha256sum -c SHA256SUMS` desde `data/` o calcular cada hash en PowerShell con `Get-FileHash -Algorithm SHA256`.

Compilamos el [informe principal](docs/informe/bloque-1/bloque-1.tex) con pdfLaTeX y Biber. Necesitamos `babel` con español, `hyperref`, `tikz`, `biblatex` y `biblatex-ieee`.

```powershell
Set-Location docs/informe/bloque-1
pdflatex bloque-1.tex
biber bloque-1
pdflatex bloque-1.tex
pdflatex bloque-1.tex
```

Registramos las sesiones y los aportes en la [bitácora del equipo](BITACORA.md).
