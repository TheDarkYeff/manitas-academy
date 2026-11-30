# Compila y prueba los servicios reales de Neon (Postgres + Object Storage).
# Requiere haber ejecutado `neon deploy -y` y tener DATABASE_URL/AWS_* en .env.
$ErrorActionPreference = 'Stop'

& (Join-Path $PSScriptRoot 'load-env.ps1')

if (-not $env:DATABASE_URL) {
    throw 'Falta DATABASE_URL. Ejecuta primero: .\scripts\start-neon.ps1 -Deploy'
}
if (-not $env:AWS_ENDPOINT_URL_S3 -or -not $env:NEON_BUCKET) {
    throw 'Faltan las variables de Object Storage. Ejecuta: neon deploy -y'
}

Write-Host 'Compilando...'
npm run build
if ($LASTEXITCODE -ne 0) {
    throw 'npm run build falló.'
}

Write-Host 'Probando Postgres y Object Storage de Neon...'
$env:NEON_VERIFY = 'true'
.\mvnw.cmd -Dtest=NeonServicesVerificationTest test
if ($LASTEXITCODE -ne 0) {
    throw 'La verificación contra Neon falló.'
}
