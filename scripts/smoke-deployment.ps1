# Exercise the deployed entry point without creating an account or changing data.
[CmdletBinding()]
param(
    [uri]$BaseUrl = 'http://127.0.0.1:8088',
    [switch]$FrontendOnly
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http
$handler = [System.Net.Http.HttpClientHandler]::new()
$handler.AllowAutoRedirect = $false
$client = [System.Net.Http.HttpClient]::new($handler)

function Get-SmokeResponse([string]$Path, [int]$ExpectedStatus) {
    $response = $client.GetAsync($Path).GetAwaiter().GetResult()
    try {
        if ([int]$response.StatusCode -ne $ExpectedStatus) {
            throw "GET $Path returned HTTP $([int]$response.StatusCode). Expected $ExpectedStatus."
        }
        return $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
    } finally {
        $response.Dispose()
    }
}

try {
    $client.BaseAddress = $BaseUrl
    $client.Timeout = [TimeSpan]::FromSeconds(10)

    if ((Get-SmokeResponse '/healthz' 200).Trim() -ne 'ok') { throw 'Unexpected /healthz response.' }
    Write-Output 'PASS Nginx health endpoint'

    $index = Get-SmokeResponse '/' 200
    $taskPage = Get-SmokeResponse '/tasks' 200
    if ($index -notmatch '<div id="app"></div>' -or $taskPage -cne $index) {
        throw 'The main page and direct /tasks visit must both serve the Vue entry page.'
    }
    Write-Output 'PASS Vue entry page and direct /tasks visit'

    if (-not $FrontendOnly) {
        # The Spring JWT interceptor returns this JSON for an unauthenticated request.
        $api = Get-SmokeResponse '/api/tasks' 401 | ConvertFrom-Json
        if ($api.code -ne 401) { throw 'The API response is missing the expected JSON code 401.' }
        Write-Output 'PASS /api/tasks reaches the backend'
    }
} finally {
    $client.Dispose()
}
