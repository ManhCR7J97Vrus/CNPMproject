$ErrorActionPreference = 'Stop'
Push-Location -LiteralPath $PSScriptRoot
try {
    docker compose up --build @args
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
