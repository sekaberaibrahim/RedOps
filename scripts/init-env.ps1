param([switch]$Force)

$envPath = Join-Path $PSScriptRoot '..\.env'
if ((Test-Path $envPath) -and -not $Force) {
    throw "An .env file already exists. Use -Force to replace it."
}

function New-Secret([int]$Bytes = 32) {
    return [Convert]::ToHexString([Security.Cryptography.RandomNumberGenerator]::GetBytes($Bytes)).ToLowerInvariant()
}

$tenantId = [guid]::NewGuid().ToString()
@"
REDOPS_DB_PASSWORD=$(New-Secret)
REDOPS_REDIS_PASSWORD=$(New-Secret)
REDOPS_ADMIN_USERNAME=admin
REDOPS_ADMIN_PASSWORD=$(New-Secret)
REDOPS_BOOTSTRAP_TENANT_ID=$tenantId
REDOPS_BOOTSTRAP_EMAIL=admin@local.redops.invalid
REDOPS_BOOTSTRAP_PASSWORD=$(New-Secret)
SERVER_PORT=8080
"@ | Set-Content -Encoding ascii $envPath

Write-Host "Created $envPath with cryptographically random secrets."
