param(
  [Parameter(Mandatory = $true)]
  [string]$DbDump,
  [string]$MinioArchive = "",
  [string]$EnvFile = ".env",
  [string]$ComposeFile = "docker-compose.prod.yml"
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path -LiteralPath $EnvFile)) {
  throw "Env file not found: $EnvFile."
}
if (-not (Test-Path -LiteralPath $DbDump)) {
  throw "Database dump not found: $DbDump."
}

Write-Host "Restoring PostgreSQL from $DbDump"
Get-Content -LiteralPath $DbDump -Encoding utf8 | docker compose --env-file $EnvFile -f $ComposeFile exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'

if ($MinioArchive -and (Test-Path -LiteralPath $MinioArchive)) {
  $archivePath = Resolve-Path -LiteralPath $MinioArchive
  $archiveName = Split-Path -Leaf $archivePath
  $archiveDir = Split-Path -Parent $archivePath
  Write-Host "Restoring MinIO data from $archiveName"
  docker run --rm --volumes-from sales-intel-minio-prod -v "${archiveDir}:/backup" alpine sh -c "cd /data && tar xzf /backup/$archiveName"
}

Write-Host "Restore completed. Restart backend after restore if it was running during the operation."
