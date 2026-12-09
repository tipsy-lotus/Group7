# Generate local credentials once. Never replace an existing environment file.
[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$envPath = Join-Path $projectRoot '.env'
$templatePath = Join-Path $projectRoot '.env.example'

if (Test-Path -LiteralPath $envPath) {
    throw '.env already exists; keep it or edit it manually. Nothing was overwritten.'
}

function New-RandomHex {
    $bytes = New-Object byte[] 32
    $generator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $generator.GetBytes($bytes) } finally { $generator.Dispose() }
    return [BitConverter]::ToString($bytes).Replace('-', '').ToLowerInvariant()
}

$content = [System.IO.File]::ReadAllText($templatePath)
foreach ($key in @('DB_PASSWORD', 'MYSQL_ROOT_PASSWORD', 'JWT_SECRET')) {
    $pattern = '(?m)^' + $key + '=[^\r\n]*'
    if (-not [regex]::IsMatch($content, $pattern)) { throw "Missing template key: $key" }
    $content = [regex]::Replace($content, $pattern, ($key + '=' + (New-RandomHex)))
}

# CreateNew also protects an environment file created concurrently.
$stream = [System.IO.File]::Open($envPath, [System.IO.FileMode]::CreateNew, [System.IO.FileAccess]::Write)
try {
    $bytes = [System.Text.UTF8Encoding]::new($false).GetBytes($content)
    $stream.Write($bytes, 0, $bytes.Length)
} finally { $stream.Dispose() }
Write-Output 'Created .env with independent random credentials. Values were not printed.'
