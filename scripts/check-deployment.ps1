# Check A's Compose configuration; -ReadyToStart also checks B/C artifacts and Docker Engine.
[CmdletBinding()]
param([switch]$ReadyToStart)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
Push-Location $projectRoot
try {
    if (-not (Test-Path -LiteralPath '.env')) { throw 'Run ./scripts/init-env.ps1 first.' }
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { throw 'Docker CLI is missing. Install/start Docker Desktop with Linux containers.' }
    & docker compose --env-file .env config --quiet
    if ($LASTEXITCODE -ne 0) { throw 'Compose validation failed.' }
    Write-Output 'Compose syntax and required variables passed.'

    if ($ReadyToStart) {
        $missing = @('backend/Dockerfile', 'frontend/Dockerfile') | Where-Object { -not (Test-Path -LiteralPath $_) }
        if ($missing) { throw ('B/C integration artifacts are missing: ' + ($missing -join ', ')) }
        $engineType = & docker info --format '{{.OSType}}'
        if ($LASTEXITCODE -ne 0) { throw 'Docker Engine is unavailable.' }
        if ($engineType.Trim() -ne 'linux') { throw 'Switch Docker Desktop to Linux containers.' }
        Write-Output 'Build files and engine are available. Verify the health/proxy contracts in docs/deployment.md before starting.'
    }
} finally { Pop-Location }
