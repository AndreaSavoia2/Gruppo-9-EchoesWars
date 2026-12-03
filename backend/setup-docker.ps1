Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$backendDirectory = Split-Path -Parent $MyInvocation.MyCommand.Path
$envFile = Join-Path $backendDirectory '.env'
$exampleFile = Join-Path $backendDirectory '.env.example'

function New-RandomBytesBase64([int] $length) {
    $bytes = New-Object byte[] $length
    $generator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $generator.GetBytes($bytes) } finally { $generator.Dispose() }
    return [Convert]::ToBase64String($bytes)
}

function New-RandomBytesHex([int] $length) {
    $bytes = New-Object byte[] $length
    $generator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $generator.GetBytes($bytes) } finally { $generator.Dispose() }
    return (($bytes | ForEach-Object { $_.ToString('x2') }) -join '')
}

function Set-EnvValue([string] $key, [string] $value) {
    $script:content = $script:content -replace "(?m)^$([regex]::Escape($key))=.*$", "$key=$value"
    if ($script:content -notmatch "(?m)^$([regex]::Escape($key))=") {
        if (-not $script:content.EndsWith("`n")) { $script:content += "`n" }
        $script:content += "$key=$value`n"
    }
}

if (-not (Test-Path -LiteralPath $envFile)) {
    Copy-Item -LiteralPath $exampleFile -Destination $envFile
    $script:content = Get-Content -LiteralPath $envFile -Raw
} else {
    Write-Host '.env already exists. Existing values will be preserved.'
    $script:content = Get-Content -LiteralPath $envFile -Raw
}

function Ensure-GeneratedSecret([string] $key, [int] $bytes, [ValidateSet('base64', 'hex')] [string] $format) {
    $match = [regex]::Match($script:content, "(?m)^$([regex]::Escape($key))=(.*)$")
    $current = if ($match.Success) { $match.Groups[1].Value.Trim() } else { '' }
    $shouldGenerate = [string]::IsNullOrWhiteSpace($current) -or $current -eq 'generated-by-setup-script' -or $current -like 'change-this-*' -or $current -like 'sostituisci-*' -or $current -like 'SOSTITUISCI_*'
    if ($shouldGenerate) {
        $value = if ($format -eq 'hex') { New-RandomBytesHex $bytes } else { New-RandomBytesBase64 $bytes }
        Set-EnvValue $key $value
    }
}

Ensure-GeneratedSecret 'POSTGRES_PASSWORD' 32 'base64'
Ensure-GeneratedSecret 'JWT_KEY_STORE_PASSWORD' 32 'base64'
Ensure-GeneratedSecret 'GARAGE_DEFAULT_SECRET_KEY' 32 'base64'
Ensure-GeneratedSecret 'GARAGE_RPC_SECRET' 32 'hex'
Ensure-GeneratedSecret 'GARAGE_ADMIN_TOKEN' 32 'base64'
Ensure-GeneratedSecret 'GARAGE_METRICS_TOKEN' 32 'base64'

$accessMatch = [regex]::Match($script:content, '(?m)^GARAGE_DEFAULT_ACCESS_KEY=(.*)$')
if (-not $accessMatch.Success -or [string]::IsNullOrWhiteSpace($accessMatch.Groups[1].Value) -or $accessMatch.Groups[1].Value.Trim() -eq 'generated-by-setup-script') {
    Set-EnvValue 'GARAGE_DEFAULT_ACCESS_KEY' ('GK' + (New-RandomBytesHex 16))
}

Set-EnvValue 'STORAGE_S3_ACCESS_KEY' ([regex]::Match($script:content, '(?m)^GARAGE_DEFAULT_ACCESS_KEY=(.*)$').Groups[1].Value.Trim())
Set-EnvValue 'STORAGE_S3_SECRET_KEY' ([regex]::Match($script:content, '(?m)^GARAGE_DEFAULT_SECRET_KEY=(.*)$').Groups[1].Value.Trim())
Set-EnvValue 'GARAGE_DEFAULT_BUCKET' 'echoeswar-images'
Set-EnvValue 'STORAGE_S3_BUCKET' 'echoeswar-images'
Set-EnvValue 'STORAGE_S3_REGION' 'garage'
Set-EnvValue 'STORAGE_PUBLIC_BASE_URL' 'http://echoeswar-images.web.garage.localhost:3902'
Set-EnvValue 'CORS_ALLOWED_ORIGINS' 'http://localhost:5173,http://localhost:3000,http://localhost:5500'

Set-Content -LiteralPath $envFile -Value $script:content -NoNewline

$garageFile = Join-Path $backendDirectory 'garage\garage.toml'
$garageExampleFile = Join-Path $backendDirectory 'garage\garage.toml.example'
if (-not (Test-Path -LiteralPath $garageFile)) {
    Copy-Item -LiteralPath $garageExampleFile -Destination $garageFile
}
$garageConfig = Get-Content -LiteralPath $garageFile -Raw
$garageConfig = $garageConfig.Replace('GARAGE_RPC_SECRET_PLACEHOLDER', [regex]::Match($script:content, '(?m)^GARAGE_RPC_SECRET=(.*)$').Groups[1].Value.Trim())
$garageConfig = $garageConfig.Replace('GARAGE_ADMIN_TOKEN_PLACEHOLDER', [regex]::Match($script:content, '(?m)^GARAGE_ADMIN_TOKEN=(.*)$').Groups[1].Value.Trim())
$garageConfig = $garageConfig.Replace('GARAGE_METRICS_TOKEN_PLACEHOLDER', [regex]::Match($script:content, '(?m)^GARAGE_METRICS_TOKEN=(.*)$').Groups[1].Value.Trim())
Set-Content -LiteralPath $garageFile -Value $garageConfig -NoNewline

Write-Host '.env and Garage credentials are ready. Start the stack with: docker compose up --build'
