# Carga el .env en el proceso actual sin ejecutar su contenido ni mostrar secretos.
param([string]$EnvFile = (Join-Path $PSScriptRoot '..\.env'))

$ErrorActionPreference = 'Stop'
if (-not (Test-Path -LiteralPath $EnvFile -PathType Leaf)) {
    throw "No se encontró el archivo de entorno: $EnvFile"
}

foreach ($entry in Get-Content -LiteralPath $EnvFile -Encoding utf8) {
    $line = $entry.Trim()
    if (-not $line -or $line.StartsWith('#')) { continue }
    if ($line -notmatch '^([A-Za-z_][A-Za-z0-9_]*)=(.*)$') {
        throw 'Formato inválido en .env: se espera NOMBRE=valor.'
    }
    $variableName = $Matches[1]
    $variableValue = $Matches[2].Trim()
    if ($variableValue.Length -ge 2 -and (
        ($variableValue.StartsWith('"') -and $variableValue.EndsWith('"')) -or
        ($variableValue.StartsWith("'") -and $variableValue.EndsWith("'")))) {
        $variableValue = $variableValue.Substring(1, $variableValue.Length - 2)
    }
    [Environment]::SetEnvironmentVariable($variableName, $variableValue, 'Process')
}
Write-Host 'Variables de .env cargadas en esta terminal.'
