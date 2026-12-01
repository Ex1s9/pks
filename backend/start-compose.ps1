$ErrorActionPreference = "Stop"
$root = Resolve-Path (Join-Path $PSScriptRoot "..")
$envFile = Join-Path $root ".env"

if (-not (Test-Path $envFile)) {
    throw "Create .env in the project root from .env.example first."
}

docker compose --env-file $envFile -f (Join-Path $PSScriptRoot "docker-compose.yml") up -d --wait
