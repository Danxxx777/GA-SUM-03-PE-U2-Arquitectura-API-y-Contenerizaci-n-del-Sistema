param(
    [Parameter(Mandatory)][ValidateSet('sin-cache','con-cache','arranque')][string]$Modo,
    [Parameter(Mandatory)][ValidateSet('multi','single')][string]$Variante,
    [Parameter(Mandatory)][ValidateRange(1,999)][int]$Repeticion,
    [string]$Csv = 'data/b1-nueva-campana.csv',
    [string]$Docker = 'docker',
    [switch]$SinPuerto
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
Push-Location $root
try {
    $image = "postulaciones:b1-$Variante"
    $context = 'src/postulaciones'
    $recipe = if ($Variante -eq 'multi') { 'Dockerfile' } else { 'Dockerfile.single' }
    $revision = git rev-parse HEAD
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo identificar la revision.' }
    $date = [DateTimeOffset]::Now
    $csvPath = if ([IO.Path]::IsPathRooted($Csv)) {
        [IO.Path]::GetFullPath($Csv)
    } else {
        [IO.Path]::GetFullPath((Join-Path $root $Csv))
    }
    $original = [IO.Path]::GetFullPath((Join-Path $root 'data/b1.csv'))
    if ($csvPath -eq $original) { throw 'Usa un CSV separado del registro original.' }
    $null = New-Item -ItemType Directory -Path (Split-Path -Parent $csvPath) -Force
    $metric = switch ($Modo) {
        'sin-cache' { 'build_no_cache' }
        'con-cache' { 'build_cached_change' }
        'arranque' { 'startup_healthy' }
    }
    function Guardar($nombre, $valor, $unidad, $estado) {
        [pscustomobject][ordered]@{
            run_id = "b1-$Variante-$nombre-r$Repeticion-$($date.ToString('yyyyMMddHHmmssfff'))"
            timestamp_iso8601 = $date.ToString('o')
            commit = $revision
            variant = $Variante
            repetition = $Repeticion
            metric = $nombre
            value = $valor
            unit = $unidad
            status = $estado
        } | Export-Csv -LiteralPath $csvPath -Append -NoTypeInformation -Encoding UTF8
    }

    try {
        if ($Modo -eq 'arranque') {
            $override = "services:`n  postulaciones:`n    image: $image"
            if ($SinPuerto) { $override += "`n    ports: !reset []" }
            $override |
                & $Docker compose -f docker-compose.yml -f - up -d --no-deps --no-build `
                    --pull never --force-recreate --wait --wait-timeout 120 postulaciones
            if ($LASTEXITCODE -ne 0) { throw 'Compose no confirmo el arranque.' }
            $state = & $Docker inspect pe-postulaciones --format '{{json .State}}' | ConvertFrom-Json
            if ($LASTEXITCODE -ne 0) { throw 'No se pudo inspeccionar el contenedor.' }
            $probe = $state.Health.Log | Where-Object ExitCode -eq 0 | Select-Object -First 1
            if ($state.Health.Status -ne 'healthy' -or -not $probe) { throw 'No se confirmo healthy.' }
            $seconds = ([DateTimeOffset]$probe.End - [DateTimeOffset]$state.StartedAt).TotalSeconds
        } else {
            $flags = @()
            $source = Join-Path $root "$context/src/main/java/ec/uteq/ssdc/postulaciones/Aplicacion.java"
            $backup = $null
            if ($Modo -eq 'sin-cache') { $flags += '--no-cache' }
            try {
                if ($Modo -eq 'con-cache') {
                    $backup = [IO.File]::ReadAllBytes($source)
                    if (([IO.File]::ReadAllText($source)) -match '(?m)^// B1 cache ') {
                        throw 'Retira el comentario temporal anterior antes de medir.'
                    }
                    [IO.File]::AppendAllText($source, "`n// B1 cache $Variante R$Repeticion $([guid]::NewGuid())`n")
                }
                $timer = [Diagnostics.Stopwatch]::StartNew()
                & $Docker build @flags --progress=plain -f "$context/$recipe" -t $image $context
                $code = $LASTEXITCODE
                $timer.Stop()
                if ($code -ne 0) { throw "Docker build termino con codigo $code." }
                $seconds = $timer.Elapsed.TotalSeconds
            } finally {
                if ($null -ne $backup) { [IO.File]::WriteAllBytes($source, $backup) }
            }
        }
    } catch {
        Guardar $metric '' 'seconds' 'error'
        throw
    }

    Guardar $metric ($seconds.ToString([Globalization.CultureInfo]::InvariantCulture)) 'seconds' 'ok'
    if ($Modo -eq 'sin-cache') {
        $bytes = & $Docker image inspect $image --format '{{.Size}}'
        if ($LASTEXITCODE -ne 0 -or $bytes -notmatch '^\d+$') {
            Guardar 'image_size' '' 'bytes' 'error'
            throw 'No se pudo leer el tamano de la imagen.'
        }
        Guardar 'image_size' $bytes 'bytes' 'ok'
    }
    Write-Output "$Variante R$Repeticion $metric $seconds s. CSV: $csvPath"
} finally {
    Pop-Location
}
