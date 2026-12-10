# Gateway del SSDC

Gateway de E2 implementado con Java 25 y Spring Boot 4.1.3. Expone `GET /health` y enruta las operaciones del contrato desde `docs/contrato-integracion.md`.

## Configuración

Las variables conservan los nombres del contrato: `PORT`, `JWT_ISSUER`, `IDENTIDAD_URL`, `CONVOCATORIAS_URL`, `NOTIFICACIONES_URL`, `POSTULACIONES_URL`, `EVALUACION_URL`, `AUDITORIA_URL`, `IA_URL`, `TIMEOUT_SEGUNDOS`, `CB_FALLOS`, `CB_VENTANA_SEGUNDOS`, `CB_PRUEBA_SEGUNDOS`, `LIMITE_POR_MINUTO` y `LIMITE_LOGIN_POR_MINUTO`.

Al iniciar, el gateway solicita la clave pública RS256 a identidad cada 2 segundos. Tras 60 segundos registra el retraso y continúa reintentando hasta obtenerla. Mientras no la obtiene, las rutas protegidas responden 503; login y refresh siguen siendo rutas públicas.

## Resiliencia

- El plazo total de una solicitud es de 3 segundos, con reintentos incluidos.
- Solo `GET` se reintenta, hasta dos veces, con 200 ms entre intentos.
- Hay un circuit breaker por servicio destino: se abre al alcanzar cinco fallos en 30 segundos y queda abierto 15 segundos.
- Después de los 15 segundos se admite un intento de prueba. Si falla, el circuito vuelve a abrirse.
- El límite es 60 solicitudes por minuto por IP y 10 por minuto para login.
- Si el destino no responde o el circuito está abierto, el gateway genera un 503 `servicio-no-disponible` con `Retry-After`. Al publicar, conserva el 503 `broker-no-disponible` que devuelve convocatorias y lo cuenta como fallo del destino.

## Construcción y ejecución

Desde la raíz del repositorio:

```powershell
docker build -t ssdc-gateway ./src/gateway
docker run --rm -e PORT=8000 -p 8000:8000 ssdc-gateway
```

Comprueba `http://localhost:8000/health`. En el compose, las URLs de los servicios usan los nombres de la red interna `ssdc-red`.
