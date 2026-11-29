<#
.SYNOPSIS
    Recrea la base de datos usada por las pruebas desde cero.

.DESCRIPTION
    Borra y vuelve a crear una base de datos exclusiva para tests. Flyway la
    migra al arrancar Spring con el perfil `test`, incluida la migración de
    fixtures V19. La contraseña de postgres se lee de POSTGRES_PASSWORD y
    nunca se muestra ni se pasa como argumento: viaja por PGPASSWORD y se
    restaura al terminar.

.EXAMPLE
    $env:POSTGRES_PASSWORD = '...'
    .\scripts\reset-test-db.ps1
#>
[CmdletBinding()]
param(
    [string]$PgBin = 'C:\Program Files\PostgreSQL\18\bin',
    [string]$DbHost = 'localhost',
    [int]$DbPort = 5433,
    [string]$DbName = 'mundo_manitas_test',
    [string]$DbOwner = 'mundo_manitas'
)

$ErrorActionPreference = 'Stop'

if (-not $env:POSTGRES_PASSWORD) {
    throw 'Definí POSTGRES_PASSWORD antes de reiniciar la base de prueba'
}

foreach ($value in @($DbName, $DbOwner)) {
    if ($value -notmatch '^[A-Za-z_][A-Za-z0-9_]*$') {
        throw "Nombre inválido: $value"
    }
}

$psql = Join-Path $PgBin 'psql.exe'
if (-not (Test-Path -LiteralPath $psql)) {
    throw "No existe psql.exe en $PgBin (pasá -PgBin)"
}

$previousPgPassword = $env:PGPASSWORD
$env:PGPASSWORD = $env:POSTGRES_PASSWORD
try {
    & $psql -v ON_ERROR_STOP=1 -h $DbHost -p "$DbPort" -U postgres -d postgres `
        -c "DROP DATABASE IF EXISTS $DbName;"
    if ($LASTEXITCODE -ne 0) {
        throw "No se pudo borrar la base $DbName (código $LASTEXITCODE)"
    }

    & $psql -v ON_ERROR_STOP=1 -h $DbHost -p "$DbPort" -U postgres -d postgres `
        -c "CREATE DATABASE $DbName OWNER $DbOwner;"
    if ($LASTEXITCODE -ne 0) {
        throw "No se pudo crear la base $DbName (código $LASTEXITCODE)"
    }
}
finally {
    if ($null -eq $previousPgPassword) {
        Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
    }
    else {
        $env:PGPASSWORD = $previousPgPassword
    }
}

Write-Host "Base de prueba lista: $DbName"
