# B2 - Resiliencia de ms-postulaciones (John Silva)

Experimento sobre el stack de `docker-compose.yml`: dos escenarios de fallo, cinco repeticiones cada uno.

| Escenario | Fallo provocado | Que se registra |
|---|---|---|
| 1 | `docker stop pe-db-postulaciones` | Respuesta de `GET /health`, del `GET` por el gateway, del `GET` directo al microservicio y del `POST` con la base caida; segundos hasta que `/health` vuelve a 200 al arrancar la base; si el registro creado antes sigue ahi |
| 2 | Se termina el proceso principal del contenedor desde dentro (`docker exec pe-postulaciones sh -c "kill 1"`) | Segundos hasta `running`, hasta `/health` 200, hasta `healthy` de Docker y hasta que el gateway vuelve a responder; reinicios antes y despues; si el registro sigue ahi |

El escenario 2 usa un fallo desde dentro del contenedor y no `docker stop` ni `docker kill`: la documentacion de Docker indica que un contenedor detenido a mano no se reinicia, y en la prueba inicial de este equipo `docker kill` se comporto asi (ver hallazgo mas abajo).

## Pasos (PowerShell, desde la raiz del repositorio)

1. `copy .env.example .env` (si no existe) y `docker compose up -d --build`; esperar a que `docker compose ps` muestre todo `healthy`.
2. Crear las cuentas de prueba POSTULANTE y EVALUADOR con `docs/api/cuentas-demo.sql` (instrucciones dentro del archivo). Usar claves exclusivas de prueba.
3. En la misma terminal:
   ```
   $env:B2_USUARIO = "<usuario POSTULANTE>"
   $env:B2_CLAVE   = "<clave>"
   cd experimentos\B2
   .\preparar-b2.ps1
   .\b2.ps1 -Escenario db
   .\b2.ps1 -Escenario ms
   .\b2.ps1 -Escenario ms -Fallo kill   # control opcional con docker kill
   ```
4. Resultados: los CSV se escriben en `data/` (`b2-escenario1-db-detenida.csv`, `b2-escenario2-proceso-terminado.csv` y, si se hace el control, `b2-escenario2-docker-kill.csv`). No se editan a mano.
5. Sumas de verificacion: se anaden al final de `data/SHA256SUMS` (el archivo es de todo el equipo; no se reemplaza). Desde `data/`:
   ```
   Get-FileHash -Algorithm SHA256 b2-*.csv | ForEach-Object { "$($_.Hash.ToLower())  $(Split-Path $_.Path -Leaf)" } | Add-Content SHA256SUMS -Encoding ASCII
   ```
   Las capturas de B2 estan en `evidencias/B2/`.

Las claves van solo en variables de entorno de la terminal; ningun archivo del repositorio las contiene.

## Configuracion necesaria en el gateway

El POST de postulaciones es un formulario multipart. Segun `docs/api/INTEGRACION.md`, el gateway debe tener
`SPRING_SERVLET_MULTIPART_ENABLED=false` para reenviarlo como bytes. Sin esa variable, el POST por el gateway
devolvia 422 (`convocatoriaId` vacio) aunque directo al microservicio daba 201. Esa variable ya esta en `docker-compose.yml`.
Los CSV `b2-escenario1-intento1-persistencia-por-gateway.csv` y `b2-escenario1-intento2-post-directo.csv` se tomaron
con el POST directo al microservicio por ese motivo; `b2-escenario1-db-detenida.csv` es el escenario 1 repetido despues con el POST por el gateway.

## Hallazgo: `docker kill` no activo la politica de reinicio

En la primera corrida del escenario 2 se uso `docker kill pe-postulaciones`. Durante 180 s el contenedor no volvio a `running`
y `RestartCount` siguio en 0, aunque el servicio tiene `restart: unless-stopped`. Se arranco a mano con `docker start`.
Esa corrida se conserva como `b2-escenario2-intento1-docker-kill-sin-reinicio.csv` (solo la repeticion 1 es valida; en la 2
el contenedor ya estaba detenido). Por eso el fallo del escenario 2 se provoca terminando el proceso principal desde dentro
del contenedor, que Docker trata como una caida del servicio. `-Fallo kill` queda como control con limite de 60 s.
