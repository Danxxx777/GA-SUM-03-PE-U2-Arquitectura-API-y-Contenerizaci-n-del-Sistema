# preparar-b2.ps1 - Deja listo el sistema para el experimento B2 (se ejecuta UNA vez).
# 1) Publica la convocatoria con la cuenta administradora (credenciales leidas del .env, no se imprimen).
# (El POST va directo al microservicio porque el gateway reenvia mal el multipart; ver README.)
# 2) Inicia sesion con la cuenta POSTULANTE de prueba y crea UNA postulacion.
# 3) Guarda el id de esa postulacion en postulacion-id.txt para que b2.ps1 la consulte.
#
# Antes de ejecutarlo, en la misma terminal (las claves no se guardan en ningun archivo):
#   $env:B2_USUARIO = "<usuario POSTULANTE de prueba>"
#   $env:B2_CLAVE   = "<clave de ese usuario>"
param(
    [string]$Gateway = "http://localhost:8000",
    [string]$Directo = "http://localhost:8004",
    [int]$Convocatoria = 1
)
$ErrorActionPreference = "Stop"
$raiz = Resolve-Path (Join-Path $PSScriptRoot "..\..")
$pdf  = Join-Path $raiz "docs\api\hoja-de-vida-demo.pdf"

if (-not $env:B2_USUARIO -or -not $env:B2_CLAVE) {
    throw "Faltan B2_USUARIO y B2_CLAVE (cuenta POSTULANTE de prueba). Ver instrucciones al inicio del script."
}

# --- lee ADMIN_USUARIO y ADMIN_CLAVE del .env sin mostrarlos ---
$env_ = @{}
Get-Content (Join-Path $raiz ".env") | ForEach-Object {
    if ($_ -match '^\s*([A-Z0-9_]+)\s*=\s*(.*)$') { $env_[$Matches[1]] = $Matches[2].Trim() }
}
$cuerpoAdmin = @{ usuario = $env_["ADMIN_USUARIO"]; clave = $env_["ADMIN_CLAVE"] } | ConvertTo-Json
$admin = Invoke-RestMethod -Method Post -Uri "$Gateway/api/v1/auth/login" -ContentType "application/json" -Body $cuerpoAdmin
Write-Host "Login administrador: OK"

# --- publica la convocatoria (si ya estaba publicada, solo avisa) ---
try {
    Invoke-RestMethod -Method Post -Uri "$Gateway/api/v1/convocatorias/$Convocatoria/publicar" `
        -Headers @{ Authorization = "Bearer $($admin.accessToken)" } | Out-Null
    Write-Host "Convocatoria $Convocatoria publicada."
} catch {
    Write-Host "Aviso al publicar la convocatoria $Convocatoria (puede que ya estuviera publicada): $($_.Exception.Message)"
}

# --- login del postulante y creacion de UNA postulacion ---
$cuerpoPost = @{ usuario = $env:B2_USUARIO; clave = $env:B2_CLAVE } | ConvertTo-Json
$post = Invoke-RestMethod -Method Post -Uri "$Gateway/api/v1/auth/login" -ContentType "application/json" -Body $cuerpoPost
Write-Host "Login postulante: OK"

$tmp = [IO.Path]::GetTempFileName()
$codigo = & curl.exe -s -o $tmp -w "%{http_code}" -X POST "$Directo/api/v1/postulaciones" `
    -H "Authorization: Bearer $($post.accessToken)" `
    -F "convocatoriaId=$Convocatoria" `
    -F "nombreCompleto=Persona de Prueba B2" `
    -F "correoContacto=prueba-b2@example.com" `
    -F "tituloCuartoNivel=Magister en Software" `
    -F "aniosExperienciaDocente=4" `
    -F "archivo=@$pdf;type=application/pdf"
$cuerpo = Get-Content $tmp -Raw
Remove-Item $tmp -ErrorAction SilentlyContinue

if ($codigo -eq "201") {
    $id = ($cuerpo | ConvertFrom-Json).id
    Set-Content -Path (Join-Path $PSScriptRoot "postulacion-id.txt") -Value $id -Encoding ASCII
    Write-Host "Postulacion creada con id $id (guardado en postulacion-id.txt)."
} elseif ($codigo -eq "409") {
    Write-Host "Ese postulante ya tiene postulacion en la convocatoria $Convocatoria. Repite con otra: .\preparar-b2.ps1 -Convocatoria 2"
} else {
    Write-Host "Respuesta inesperada HTTP $codigo : $cuerpo"
}
