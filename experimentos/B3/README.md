# B3 · Balanceo y escalado de postulaciones

Usar Docker Desktop con Compose 2.24.4 o superior, Python 3.11 o superior y PowerShell desde la raíz. La configuración B3 usa la misma base y los mismos volúmenes del proyecto principal. Realizar la campaña en un entorno local de prueba y fuera de una ejecución de B2.

## Preparar el entorno

1. Si aún no existe, copiar `.env.example` a `.env` y configurar valores de prueba. Arrancar B3 con una réplica. La compilación y la descarga de imágenes se hacen antes de cronometrar.

   ```powershell
   docker compose -f docker-compose.yml -f docker-compose.b3.yml up -d --build --wait --wait-timeout 180 --scale postulaciones=1
   docker compose -f docker-compose.yml -f docker-compose.b3.yml ps
   ```

2. Preparar una cuenta POSTULANTE y una postulación con el PDF de demostración. Se puede usar una postulación propia ya existente. Para crearla desde cero, seguir la [guía de Postman](../../docs/api/README.md) o reutilizar `preparar-b2.ps1` según la [preparación de B2](../B2/README.md). Anotar el ID del `201` y usar las credenciales del titular. Registrar la hipótesis y la revisión de Git antes de las corridas. Si se trabaja con cambios locales, conservar el conjunto de cambios usado para la campaña e identificarlo en la bitácora.

El gateway publica la API solo en `127.0.0.1:8000` durante B3 y mantiene la autenticación. Nginx resuelve el nombre de servicio por DNS de Docker y reenvía peticiones a las réplicas, que comparten PostgreSQL y la clave de firma de descargas. El límite de 10.000 solicitudes por minuto del gateway se aplica por igual a ambas condiciones. El GET medido verifica la consulta de la postulación. La descarga del PDF usa la URL local documentada para el Compose principal.

## Ejecutar la campaña y comprobar el balanceo

```powershell
python experimentos/B3/b3.py --id <ID> --campana <nombre-unico> --ram-gib <GiB>
docker compose -f docker-compose.yml -f docker-compose.b3.yml ps postulaciones
docker compose -f docker-compose.yml -f docker-compose.b3.yml logs --tail 25 balanceador
```

Sustituir los tres valores entre `< >`. El script pide la cuenta de prueba y oculta la clave. Para automatizar el acceso acepta `B3_USUARIO` y `B3_CLAVE` desde el entorno. Se inicia sesión antes de cada corrida. Evitar mostrar credenciales, JWT o URLs firmadas en la captura o en el video.

El script alterna 1 y 3 réplicas en cada una de tres repeticiones, espera a que las réplicas respondan por el balanceador y registra exactamente 500 solicitudes con 20 clientes simultáneos por corrida. Cada solicitud usa una conexión HTTP al mismo gateway. Las comprobaciones previas quedan fuera de la carga medida. El encabezado de diagnóstico de Nginx permite comprobar la IP de destino de los HTTP 200, y el identificador de corrida permite encontrarlos en su registro de acceso. Las corridas se guardan por separado en `data/b3/<nombre-unico>/`, junto con el índice y la descripción del equipo. Una campaña interrumpida se conserva en su directorio. Para repetir, usar un nombre nuevo.

El tiempo `hasta_listas_s` empieza al solicitar el número de réplicas y termina al comprobar por el gateway un HTTP 200 de cada IP esperada. Para tres réplicas mide el paso de una a tres e incluye la reconciliación de Compose, la salud de las réplicas y el descubrimiento en Nginx. Para una réplica registra el tiempo hasta validar ese escenario, incluida la reducción desde tres en las repeticiones 2 y 3.

## Generar y verificar resultados

```powershell
python analysis/b1.py
python analysis/b2.py
python analysis/b3.py data/b3/<nombre-unico> --registrar-hashes
```

El análisis de B3 produce `docs/figuras/b3-resultados.tex` y agrega al manifiesto SHA-256 las siete entradas CSV de la campaña. El rango del p95 es el entero inmediatamente superior a `0,95 × cantidad de éxitos`. Media y p95 usan respuestas HTTP 200. Rendimiento y porcentaje de errores usan el total de intentos. La figura compara las medias de las tres corridas por condición y la tabla conserva sus resultados individuales.

Verificar las sumas desde `data/` con `sha256sum -c SHA256SUMS` o con PowerShell:

```powershell
Push-Location data
try {
    Get-Content SHA256SUMS | ForEach-Object {
        $esperado, $archivo = $_ -split '\s+', 2
        if ((Get-FileHash -Algorithm SHA256 -LiteralPath $archivo).Hash -ne $esperado) {
            throw "SHA-256 distinto en $archivo"
        }
    }
    'SHA-256 verificados'
} finally {
    Pop-Location
}
```

Guardar la captura propia en `evidencias/B3/` y enlazarla junto con la campaña elegida en el informe. Completar la discusión con las cifras medidas antes de compilar el PDF de entrega.

## Volver al despliegue principal

```powershell
docker compose -f docker-compose.yml -f docker-compose.b3.yml stop balanceador
docker compose -f docker-compose.yml -f docker-compose.b3.yml rm -f balanceador
docker compose up -d --wait --scale postulaciones=1
```
