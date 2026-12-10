# B1 - Cómo repetir la comparación

Ejecutar desde la raíz del repositorio en PowerShell, con Docker Desktop iniciado. El servicio es `ms-postulaciones`. Se usa el mismo código y el mismo Compose para las dos imágenes. El Dockerfile multietapa termina en Temurin JRE sobre Alpine y el de una etapa conserva Maven y el JDK sobre Ubuntu. Por eso el resultado compara las configuraciones completas de las dos imágenes.

## Preparación

```powershell
$docker = 'C:\Program Files\Docker\Docker\resources\bin\docker.exe'
& $docker version
& $docker compose version
& $docker pull maven:3.10.2-eclipse-temurin-25-noble
& $docker pull eclipse-temurin:25.0.5_8-jre-alpine-3.24
git rev-parse HEAD
```

Si el ejecutable está en el `PATH`, usar `$docker = 'docker'`. Si Compose no encuentra `docker-credential-desktop`, añadir el directorio del ejecutable al `PATH` de la terminal. Crear `.env` desde `.env.example` y configurar claves locales de prueba. Registrar sistema operativo, CPU, RAM y memoria asignada a Docker antes de medir. Las dos imágenes base deben estar descargadas.

## Tamaño y construcción

El script [b1.ps1](b1.ps1) automatiza una corrida y agrega las observaciones a un CSV separado del original. Por ejemplo, `./experimentos/B1/b1.ps1 -Modo sin-cache -Variante multi -Repeticion 1`. Repetir con `single` y el orden indicado abajo. Usar `-Modo con-cache` luego de preparar la caché y `-Modo arranque` con las dependencias saludables. En modo `con-cache`, el script cambia un comentario y restaura el archivo al terminar. Si Docker no está en el `PATH`, pasar su ruta con `-Docker $docker`. Los bloques de esta guía permiten repetir el procedimiento manualmente.

```powershell
function Medir-ConstruccionB1($variante, $repeticion, [switch]$SinCache) {
    $archivo = if ($variante -eq 'multi') { 'Dockerfile' } else { 'Dockerfile.single' }
    $imagen = "postulaciones:b1-$variante"
    $opciones = if ($SinCache) { @('--no-cache') } else { @() }
    $reloj = [Diagnostics.Stopwatch]::StartNew()
    & $docker build @opciones --progress=plain -f "src/postulaciones/$archivo" -t $imagen src/postulaciones
    $codigo = $LASTEXITCODE
    $reloj.Stop()
    if ($codigo -ne 0) { throw "Falló $variante R$repeticion. Código $codigo" }
    $segundos = $reloj.Elapsed.TotalSeconds.ToString([Globalization.CultureInfo]::InvariantCulture)
    "$variante R$repeticion segundos=$segundos"
    if ($SinCache) {
        & $docker image inspect $imagen --format '{{.Size}}'
        if ($LASTEXITCODE -ne 0) { throw "No se pudo leer el tamaño de $imagen" }
    }
}
```

1. Ejecutar `Medir-ConstruccionB1 multi 1 -SinCache` y `Medir-ConstruccionB1 single 1 -SinCache`. Registrar la duración y el tamaño en bytes de cada imagen. En R2 ejecutar primero `single` y en R3 primero `multi`.
2. Para la reconstrucción con caché, conservar la caché preparada por los builds anteriores. Antes de cada corrida, añadir o sustituir un único comentario al final de `src/postulaciones/src/main/java/ec/uteq/ssdc/postulaciones/Aplicacion.java`. Usar un texto distinto para cada variante y repetición, por ejemplo `// B1 cache multi R1`. Si se repite toda la campaña, añadir un identificador nuevo para evitar reutilizar la compilación de una campaña anterior.
3. Guardar el comentario y correr `Medir-ConstruccionB1 multi 1` o `Medir-ConstruccionB1 single 1`, según corresponda. Comprobar que `dependency:go-offline` aparece como `CACHED` y que `mvn -B package` vuelve a ejecutarse. Hacer tres repeticiones por variante y retirar el comentario al final.

## Arranque

Levantar primero las dependencias con `& $docker compose up -d --wait postulaciones`. Para cada arranque de prueba, recrear únicamente postulaciones. El intervalo se calcula desde `StartedAt` hasta el fin de la primera sonda exitosa registrada por Docker.

```powershell
function Medir-ArranqueB1($variante, $repeticion) {
    "services:`n  postulaciones:`n    image: postulaciones:b1-$variante" |
        & $docker compose -f docker-compose.yml -f - up -d --no-deps --no-build `
            --pull never --force-recreate --wait --wait-timeout 120 postulaciones
    if ($LASTEXITCODE -ne 0) { throw "Falló el arranque de $variante R$repeticion" }
    $estado = & $docker inspect pe-postulaciones --format '{{json .State}}' | ConvertFrom-Json
    $sonda = $estado.Health.Log | Where-Object ExitCode -eq 0 | Select-Object -First 1
    if ($estado.Health.Status -ne 'healthy' -or -not $sonda) { throw 'No se confirmó healthy' }
    $segundos = ([DateTimeOffset]$sonda.End - [DateTimeOffset]$estado.StartedAt).TotalSeconds
    "$variante R$repeticion segundos=$($segundos.ToString([Globalization.CultureInfo]::InvariantCulture))"
}
```

Ejecutar `Medir-ArranqueB1 multi 1` y `Medir-ArranqueB1 single 1`. Invertir el orden en R2 y volver al orden inicial en R3. Mantener las dependencias saludables durante la comparación y conservar las corridas lentas que terminen correctamente.

## Datos y evidencia

- [Plan e hipótesis](PLAN.md).
- [Mediciones del 9 de diciembre](../../data/b1.csv), transcritas de la terminal. Para una campaña nueva, guardar los valores en un CSV separado y registrar la fecha y hora de cada corrida. Los estados fallidos se registran sin valor y con su motivo en la salida de ejecución.
- [SHA-256](../../data/SHA256SUMS). Para verificar B1, comparar el valor de `Get-FileHash data/b1.csv -Algorithm SHA256` con la entrada de `b1.csv`.
- [Capturas de tamaños y arranques](../../evidencias/B1/).
- Desde la raíz, `python analysis/b1.py` genera la tabla y el gráfico de barras de [la sección del informe](../../docs/b1.tex) a partir de las 24 observaciones. El fragmento generado queda en `docs/figuras/b1-resultados.tex`.
