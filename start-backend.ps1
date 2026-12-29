param([switch]$Banco)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$configuracao = Join-Path $PSScriptRoot '.env'
if (-not (Test-Path -LiteralPath $configuracao)) {
    throw 'Copie .env.example para .env e configure banco, JWT e administrador inicial conforme o README.'
}
Get-Content -LiteralPath $configuracao -Encoding UTF8 | ForEach-Object {
    if ($_ -match '^([A-Z][A-Z0-9_]*)=(.*)$') {
        [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process')
    }
}
if ($Banco) {
    & docker compose up -d --wait
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
& .\mvnw.cmd spring-boot:run
exit $LASTEXITCODE
