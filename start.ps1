$ErrorActionPreference = 'Stop'
if (-not (Get-Command node -ErrorAction SilentlyContinue)) {
    throw 'Instale Node.js 22.12 ou superior para iniciar o Petshop.'
}
& node (Join-Path $PSScriptRoot 'scripts/dev.mjs')
exit $LASTEXITCODE
