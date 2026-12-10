# Origen del código de identidad, convocatorias, notificaciones y gateway

Estos cuatro servicios no se escribieron en este repositorio. Son del SSDC del equipo CHRS, que es público:
https://github.com/Johnst2000/pfc-ssdc-distribuido

Se copiaron sin cambios, del commit `245f99f4714fcf14fcb1d5c4af8023002b27a3ab` (entrega E2 de CHRS), con el permiso del equipo. Se
necesitan porque `ms-postulaciones` valida el JWT con la clave pública de `identidad` y consulta a `convocatorias`, y la demostración pasa por el `gateway`.

| Servicio | Autoría según el historial del repositorio de CHRS |
|---|---|
| `identidad` | Aldair Herrera (equipo CHRS) |
| `convocatorias` | John Silva |
| `notificaciones` | John Silva |
| `gateway` | Joseph Calderón (equipo CHRS) |

El servicio de esta práctica es `postulaciones` (`src/postulaciones/`), escrito por este grupo a partir del contrato OpenAPI de John Silva.
