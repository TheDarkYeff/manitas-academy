# Levanta la app con Neon usando las variables de .env (sin `neon login`).
# Uso: .\scripts\start-neon.ps1            (despliega solo si falta DATABASE_URL)
#      .\scripts\start-neon.ps1 -Deploy   (fuerza `neon deploy -y`)
param([switch]$Deploy)

$ErrorActionPreference = 'Stop'
$loadEnv = Join-Path $PSScriptRoot 'load-env.ps1'

& $loadEnv
if (-not $env:NEON_API_KEY) {
    throw 'Falta NEON_API_KEY en .env. Crea una API key en Neon Console y pégala ahí.'
}
if (-not (Get-Command neon -ErrorAction SilentlyContinue)) {
    throw 'No se encontró el CLI de Neon. Instálalo con: npm i -g neon@latest'
}

if ($Deploy -or -not $env:DATABASE_URL) {
    Write-Host 'Desplegando servicios de Neon y actualizando .env...'
    neon deploy -y
    & $loadEnv
}

if (-not $env:DATABASE_URL) {
    throw 'Neon no entregó DATABASE_URL. Revisa la salida de `neon deploy`.'
}

Write-Host 'Compilando la app...'
npm run build
if ($LASTEXITCODE -ne 0) {
    throw 'npm run build falló.'
}

Write-Host 'Iniciando en http://localhost:8080 ...'
npm start
