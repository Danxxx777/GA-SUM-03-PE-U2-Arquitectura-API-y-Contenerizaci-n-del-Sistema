# b2.ps1 - Experimento B2: resiliencia de ms-postulaciones.
#   Escenario 1 (db):   se DETIENE la base de datos; se registra la respuesta de la API y del /health;
#                       luego se arranca la base y se mide cuanto tarda la API en volver a responder.
#   Escenario 2 (ms):   se hace fallar el microservicio y se mide cuanto tarda la politica "restart: unless-stopped"
#                       en devolverlo a servicio. Docker no reinicia lo que considera una parada manual.
# Cada escenario se repite 5 veces. Los CSV se escriben sin editar a mano (son la evidencia cruda).
#
# Uso (desde la carpeta experimentos\B2, con el sistema levantado y despues de preparar-b2.ps1):
#   $env:B2_USUARIO = "<usuario POSTULANTE de prueba>"; $env:B2_CLAVE = "<su clave>"
#   .\b2.ps1                 # corre los dos escenarios
#   .\b2.ps1 -Escenario db   # solo el 1
#   .\b2.ps1 -Escenario ms  # solo el 2 (fallo "proceso" por defecto)
#   .\b2.ps1 -Escenario ms -Fallo kill   # control con docker kill
param(
    [ValidateSet("todos","db","ms")][string]$Escenario = "todos",
    [ValidateSet("proceso","kill")][string]$Fallo = "proceso",
    [int]$Repeticiones = 5,
    [string]$Gateway = "http://localhost:8000",
    [string]$Directo = "http://localhost:8004",
    [int]$Convocatoria = 1
)
$ErrorActionPreference = "Stop"
# Los CSV originales van a data/ (carpeta del equipo); el script y su README quedan en experimentos/B2
$dirDatos = Join-Path $PSScriptRoot "..\..\data"
if (-not (Test-Path $dirDatos)) { New-Item -ItemType Directory -Path $dirDatos | Out-Null }
$contMs = "pe-postulaciones"
$contDb = "pe-db-postulaciones"
$pdf = Resolve-Path (Join-Path $PSScriptRoot "..\..\docs\api\hoja-de-vida-demo.pdf")
$archivoId = Join-Path $PSScriptRoot "postulacion-id.txt"
if (-not (Test-Path $archivoId)) { throw "No existe postulacion-id.txt. Ejecuta primero .\preparar-b2.ps1" }
$postulacionId = (Get-Content $archivoId -Raw).Trim()
if (-not $env:B2_USUARIO -or -not $env:B2_CLAVE) { throw "Faltan B2_USUARIO y B2_CLAVE (ver cabecera del script)." }

function Seg($x) { ([math]::Round($x, 1)).ToString([Globalization.CultureInfo]::InvariantCulture) }
function Ahora { (Get-Date).ToString("yyyy-MM-dd HH:mm:ss.fff zzz") }

# Inicia sesion y devuelve el JWT (dura 15 min; se pide uno nuevo en cada repeticion)
function Obtener-Token {
    $c = @{ usuario = $env:B2_USUARIO; clave = $env:B2_CLAVE } | ConvertTo-Json
    (Invoke-RestMethod -Method Post -Uri "$Gateway/api/v1/auth/login" -ContentType "application/json" -Body $c).accessToken
}

# Llama con curl.exe y devuelve codigo HTTP, tiempo en ms y el inicio del cuerpo (en una sola linea, sin comas)
function Invocar([string]$metodo, [string]$url, [string]$token, [string[]]$extra, [int]$maxSeg = 40) {
    $tmp = [IO.Path]::GetTempFileName()
    $a = @("-s","-o",$tmp,"-w","%{http_code}|%{time_total}","--max-time","$maxSeg","-X",$metodo)
    if ($token) { $a += @("-H","Authorization: Bearer $token") }
    if ($extra) { $a += $extra }
    $a += $url
    $salida = & curl.exe @a
    $partes = "$salida".Split("|")
    $cod = $partes[0]
    $ms = [math]::Round([double]::Parse($partes[1], [Globalization.CultureInfo]::InvariantCulture) * 1000)
    $cuerpo = ""
    if (Test-Path $tmp) { $cuerpo = [string](Get-Content $tmp -Raw -Encoding UTF8); Remove-Item $tmp -ErrorAction SilentlyContinue }
    $limpio = ($cuerpo -replace '[\r\n,;"]', ' ').Trim()
    if ($limpio.Length -gt 140) { $limpio = $limpio.Substring(0,140) }
    [pscustomobject]@{ Codigo = $cod; Ms = $ms; Cuerpo = $limpio; Crudo = $cuerpo }
}

function Estado-Docker([string]$c) {
    # devuelve "running healthy 0" = estado, salud, numero de reinicios
    (& docker inspect -f "{{.State.Status}} {{.State.Health.Status}} {{.RestartCount}}" $c) 2>$null
}

# Persistencia: GET directo al microservicio (no depende del gateway). Debe dar 200 y el mismo id
function Verificar-Dato([string]$token) {
    $r = Invocar "GET" "$Directo/api/v1/postulaciones/$postulacionId" $token $null 15
    $ok = "no"
    if ($r.Codigo -eq "200") { try { if (($r.Crudo | ConvertFrom-Json).id -eq [int]$postulacionId) { $ok = "si" } } catch {} }
    [pscustomobject]@{ Codigo = $r.Codigo; Persiste = $ok }
}

# Tiempo (con el mismo cronometro de la recuperacion) hasta que el GET POR EL GATEWAY vuelve a dar 200.
# El gateway tiene un "circuito" que se abre cuando el servicio falla y tarda en cerrarse.
function Esperar-Gateway($sw, [string]$token) {
    while ($sw.Elapsed.TotalSeconds -lt 240) {
        $r = Invocar "GET" "$Gateway/api/v1/postulaciones/$postulacionId" $token $null 5
        if ($r.Codigo -eq "200") { return (Seg $sw.Elapsed.TotalSeconds) }
        Start-Sleep -Seconds 1
    }
    return ""
}

# ------------------------- Escenario 1: se detiene la base de datos -------------------------
function Escenario-Db {
    $csv = Join-Path $dirDatos "b2-escenario1-db-detenida.csv"
    if (Test-Path $csv) { Remove-Item $csv }
    for ($i = 1; $i -le $Repeticiones; $i++) {
        Write-Host "== Escenario 1 - repeticion $i de $Repeticiones =="
        $token = Obtener-Token
        $antes = Invocar "GET" "$Directo/health" $null $null 10
        $tDetener = Ahora
        & docker stop $contDb | Out-Null
        Start-Sleep -Seconds 3                      # espera fija tras detener, igual en las 5 repeticiones
        $health = Invocar "GET" "$Directo/health" $null $null 40
        $get    = Invocar "GET" "$Gateway/api/v1/postulaciones/$postulacionId" $token $null 40
                $getD   = Invocar "GET" "$Directo/api/v1/postulaciones/$postulacionId" $token $null 40   # GET directo al microservicio, sin gateway
        $postR  = Invocar "POST" "$Gateway/api/v1/postulaciones" $token @(
                    "-F","convocatoriaId=$Convocatoria","-F","nombreCompleto=Persona de Prueba B2",
                    "-F","correoContacto=prueba-b2@example.com","-F","tituloCuartoNivel=Magister en Software",
                    "-F","aniosExperienciaDocente=4","-F","archivo=@$pdf;type=application/pdf") 40
        $dockerSalud = Estado-Docker $contMs
        # se vuelve a arrancar la base y se mide hasta que /health responde 200
        $tArranque = Ahora
        $sw = [Diagnostics.Stopwatch]::StartNew()
        & docker start $contDb | Out-Null
        $recuperacion = ""
        while ($sw.Elapsed.TotalSeconds -lt 180) {
            $h = Invocar "GET" "$Directo/health" $null $null 3
            if ($h.Codigo -eq "200") { $recuperacion = Seg $sw.Elapsed.TotalSeconds; break }
            Start-Sleep -Milliseconds 500
        }
        $token2 = Obtener-Token
        $dato = Verificar-Dato $token2
        $gw = Esperar-Gateway $sw $token2
        [pscustomobject][ordered]@{
            repeticion = $i; momento_detener = $tDetener; momento_arranque_db = $tArranque
            health_antes_http = $antes.Codigo
            health_db_caida_http = $health.Codigo; health_db_caida_ms = $health.Ms; health_db_caida_cuerpo = $health.Cuerpo
            get_db_caida_http = $get.Codigo; get_db_caida_ms = $get.Ms; get_db_caida_cuerpo = $get.Cuerpo
            get_directo_db_caida_http = $getD.Codigo; get_directo_db_caida_ms = $getD.Ms; get_directo_db_caida_cuerpo = $getD.Cuerpo
            post_db_caida_http = $postR.Codigo; post_db_caida_ms = $postR.Ms; post_db_caida_cuerpo = $postR.Cuerpo
            docker_ms_estado_salud_reinicios = $dockerSalud
            segundos_hasta_health_200 = $recuperacion
            segundos_hasta_get_gateway_200 = $gw
            get_directo_tras_recuperar_http = $dato.Codigo; dato_persiste = $dato.Persiste
        } | Export-Csv -Path $csv -Append -NoTypeInformation -Encoding UTF8
        Start-Sleep -Seconds 10
    }
    Write-Host "Escrito: $csv"
}

# ------------------------- Escenario 2: falla el microservicio -------------------------
# Fallo "proceso": se termina el proceso principal (PID 1, la JVM) DESDE DENTRO del contenedor. Para Docker es una
#                  caida del servicio y la politica "restart: unless-stopped" debe reiniciarlo.
# Fallo "kill":    "docker kill" desde fuera. En la prueba inicial de este equipo el contenedor NO se reinicio
#                  (ver README), por eso queda solo como control; con limite de 60 s y arranque manual al final.
function Escenario-Ms {
    $nombreCsv = if ($Fallo -eq "kill") { "b2-escenario2-docker-kill.csv" } else { "b2-escenario2-proceso-terminado.csv" }
    $csv = Join-Path $dirDatos $nombreCsv
    if (Test-Path $csv) { Remove-Item $csv }
    $limite = if ($Fallo -eq "kill") { 60 } else { 180 }
    for ($i = 1; $i -le $Repeticiones; $i++) {
        Write-Host "== Escenario 2 ($Fallo) - repeticion $i de $Repeticiones =="
        $antes = Invocar "GET" "$Directo/health" $null $null 10
        if ($antes.Codigo -ne "200") { throw "Antes de la repeticion $i el servicio no responde 200. Arrancalo con: docker start $contMs" }
        $reiniciosAntes = ((Estado-Docker $contMs) -split " ")[2]
        $tFallo = Ahora
        $sw = [Diagnostics.Stopwatch]::StartNew()
        if ($Fallo -eq "kill") { & docker kill $contMs | Out-Null }
        else { & docker exec $contMs sh -c "kill 1" | Out-Null }
        $tRunning = ""; $tApi = ""; $tHealthy = ""
        while ($sw.Elapsed.TotalSeconds -lt $limite) {
            $e = (Estado-Docker $contMs) -split " "
            $seg = Seg $sw.Elapsed.TotalSeconds
            # solo cuenta como recuperacion si Docker ya reinicio el contenedor (el contador de reinicios subio);
            # asi no se confunde con el instante en que el servicio aun no habia terminado de caer
            $reinicio = ([int]$e[2] -gt [int]$reiniciosAntes)
            if ($reinicio -and -not $tRunning -and $e[0] -eq "running") { $tRunning = $seg }
            if ($reinicio -and -not $tApi) {
                $h = Invocar "GET" "$Directo/health" $null $null 2
                if ($h.Codigo -eq "200") { $tApi = $seg }
            }
            if ($reinicio -and -not $tHealthy -and $e[0] -eq "running" -and $e[1] -eq "healthy") { $tHealthy = $seg }
            if ($tApi -and $tHealthy) { break }
            Start-Sleep -Milliseconds 500
        }
        $estadoFinal = Estado-Docker $contMs
        $reiniciosDespues = ($estadoFinal -split " ")[2]
        $gw = ""; $datoCodigo = ""; $datoPersiste = ""
        if (($estadoFinal -split " ")[0] -ne "running") {
            # el contenedor no volvio solo: se deja anotado y se arranca a mano para poder seguir
            Write-Host "  El contenedor NO se reinicio solo en $limite s. Arranque manual para continuar."
            & docker start $contMs | Out-Null
            $sw2 = [Diagnostics.Stopwatch]::StartNew()
            while ($sw2.Elapsed.TotalSeconds -lt 120) {
                $h = Invocar "GET" "$Directo/health" $null $null 2
                if ($h.Codigo -eq "200") { break }
                Start-Sleep -Seconds 1
            }
        }
        $token = Obtener-Token
        $dato = Verificar-Dato $token
        if ($tApi) { $gw = Esperar-Gateway $sw $token }
        [pscustomobject][ordered]@{
            repeticion = $i; metodo_fallo = $Fallo; momento_fallo = $tFallo; health_antes_http = $antes.Codigo
            segundos_hasta_running = $tRunning; segundos_hasta_health_200 = $tApi; segundos_hasta_docker_healthy = $tHealthy
            reinicio_automatico = $(if ($tApi) { "si" } else { "no" })
            reinicios_antes = $reiniciosAntes; reinicios_despues = $reiniciosDespues
            segundos_hasta_get_gateway_200 = $gw
            get_directo_tras_recuperar_http = $dato.Codigo; dato_persiste = $dato.Persiste
        } | Export-Csv -Path $csv -Append -NoTypeInformation -Encoding UTF8
        Start-Sleep -Seconds 20      # Docker espera mas entre reinicios seguidos; este margen evita que una corrida afecte a la siguiente
    }
    Write-Host "Escrito: $csv"
}

Write-Host "Inicio B2: $(Ahora) | equipo $env:COMPUTERNAME | usuario $env:USERNAME"
if ($Escenario -in @("todos","db"))   { Escenario-Db }
if ($Escenario -in @("todos","ms"))   { Escenario-Ms }
Write-Host "Fin B2: $(Ahora)"
