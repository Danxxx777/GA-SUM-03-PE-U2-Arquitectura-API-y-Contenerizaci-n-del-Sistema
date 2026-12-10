# B2 - Resiliencia de ms-postulaciones (John Silva)

Experimento sobre el stack de `docker-compose.yml`: dos escenarios de fallo, cinco repeticiones cada uno.

| Escenario | Fallo provocado | Que se registra |
|---|---|---|
| 1 | `docker stop pe-db-postulaciones` | Respuesta de `GET /health` y de `GET`/`POST /api/v1/postulaciones` con la base caida; segundos hasta que `/health` vuelve a 200 al arrancar la base; si el registro creado antes sigue ahi |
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
4. Resultados: `b2-escenario1-db-detenida.csv` y `b2-escenario2-kill-microservicio.csv`. No se editan a mano.
5. Sumas de verificacion de los CSV originales:
   ```
   Get-FileHash -Algorithm SHA256 b2-*.csv | ForEach-Object { "$($_.Hash.ToLower())  $(Split-Path $_.Path -Leaf)" } | Set-Content SHA256SUMS -Encoding ASCII
   ```

Las claves van solo en variables de entorno de la terminal; ningun archivo del repositorio las contiene.

## Hallazgo: el gateway pierde los campos del formulario multipart

Con la misma peticion `POST /api/v1/postulaciones` (formulario multipart con `curl.exe`):

| Destino | Resultado |
|---|---|
| Directo al microservicio (`:8004`) | 201, postulacion creada |
| Por el gateway (`:8000`), con y sin `-H "Expect:"` | 422, `convocatoriaId` llega vacio |
| `GET /api/v1/postulaciones/1` por el gateway | 200 |

Por eso en B2 el POST se envia directo al microservicio y el GET por el gateway. No se investigo la causa dentro del gateway (codigo reutilizado de CHRS); queda como hallazgo para el equipo.

## Hallazgo: `docker kill` no activo la politica de reinicio

En la primera corrida del escenario 2 se uso `docker kill pe-postulaciones`. Durante 180 s el contenedor no volvio a `running`
y `RestartCount` siguio en 0, aunque el servicio tiene `restart: unless-stopped`. Se arranco a mano con `docker start`.
Esa corrida se conserva como `b2-escenario2-intento1-docker-kill-sin-reinicio.csv` (solo la repeticion 1 es valida; en la 2
el contenedor ya estaba detenido). Por eso el fallo del escenario 2 se provoca terminando el proceso principal desde dentro
del contenedor, que Docker trata como una caida del servicio. `-Fallo kill` queda como control con limite de 60 s.
