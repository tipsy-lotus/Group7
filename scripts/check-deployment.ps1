# Validate Compose configuration; -ReadyToStart also checks build files and Docker Engine.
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
        $requiredFiles = @('backend/Dockerfile', 'frontend/Dockerfile', 'frontend/nginx/default.conf')
        $missing = $requiredFiles | Where-Object { -not (Test-Path -LiteralPath $_ -PathType Leaf) }
        if ($missing) { throw ('Required deployment files are missing: ' + ($missing -join ', ')) }
        $engineType = & docker info --format '{{.OSType}}'
        if ($LASTEXITCODE -ne 0) { throw 'Docker Engine is unavailable.' }
        if ($engineType.Trim() -ne 'linux') { throw 'Switch Docker Desktop to Linux containers.' }
        Write-Output 'Build files and Linux engine are available. After startup, run ./scripts/smoke-deployment.ps1.'
    }
} finally { Pop-Location }
