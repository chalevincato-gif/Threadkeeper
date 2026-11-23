# Threadkeeper one-time database setup.
# Creates a dedicated database + application user. Does not touch existing databases/users.
# Run: powershell -ExecutionPolicy Bypass -File backend\scripts\setup-database.ps1
$ErrorActionPreference = 'Stop'
$existingEnv = Join-Path (Split-Path $PSScriptRoot -Parent) '.env'
if (Test-Path -LiteralPath $existingEnv) { throw 'backend/.env already exists. Preserve it and configure an existing database manually.' }
$psql = if ($env:THREADKEEPER_PSQL) { $env:THREADKEEPER_PSQL } else { (Get-Command psql -ErrorAction Stop).Source }

Write-Host '=== Threadkeeper database setup ==='
Write-Host 'This creates: database "threadkeeper", user "threadkeeper_app" (random local password).'
Write-Host 'Existing databases and users are NOT modified.'
Write-Host ''

$attempt = 0
$connected = $false
while (-not $connected -and $attempt -lt 3) {
  $attempt += 1
  $secure = Read-Host -AsSecureString "Enter postgres admin password (attempt $attempt of 3)"
  $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
  $env:PGPASSWORD = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
  & $psql -h 127.0.0.1 -p 5432 -U postgres -d postgres -tAc 'select 1;' 2>$null | Out-Null
  if ($LASTEXITCODE -eq 0) { $connected = $true } else { Write-Host 'Connection failed, please retry.' }
}
if (-not $connected) { Write-Host 'Could not connect. Aborting.'; $env:PGPASSWORD = $null; pause; exit 1 }

$appPassword = -join ((48..57) + (65..90) + (97..122) | Get-Random -Count 24 | ForEach-Object { [char]$_ })

$userExists = & $psql -h 127.0.0.1 -p 5432 -U postgres -d postgres -tAc "select 1 from pg_roles where rolname='threadkeeper_app';"
if ($userExists -ne '1') {
  & $psql -h 127.0.0.1 -p 5432 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "create user threadkeeper_app with password '$appPassword';"
  Write-Host 'User threadkeeper_app created.'
} else {
  $env:PGPASSWORD = $null
  throw 'threadkeeper_app already exists. No password was changed. Configure backend/.env manually with its existing credentials.'
}

$dbExists = & $psql -h 127.0.0.1 -p 5432 -U postgres -d postgres -tAc "select 1 from pg_database where datname='threadkeeper';"
if ($dbExists -ne '1') {
  & $psql -h 127.0.0.1 -p 5432 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "create database threadkeeper owner threadkeeper_app;"
  Write-Host 'Database threadkeeper created.'
} else {
  Write-Host 'Database threadkeeper already exists; leaving it untouched.'
}
$env:PGPASSWORD = $null

$backendDir = Split-Path $PSScriptRoot -Parent
New-Item -ItemType Directory -Force -Path $backendDir | Out-Null
$envLines = @(
  'DB_HOST=127.0.0.1',
  'DB_PORT=5432',
  'DB_NAME=threadkeeper',
  'DB_USER=threadkeeper_app',
  "DB_PASSWORD=$appPassword",
  'HTTP_PORT=8080'
)
Set-Content -Path "$backendDir\.env" -Value $envLines -Encoding ascii
Write-Host ''
Write-Host 'SUCCESS. Credentials written to backend\.env (keep this file private; it is gitignored).'
Write-Host 'You can close this window.'
pause
