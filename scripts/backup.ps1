param(
  [string]$EnvFile = ".env",
  [string]$ComposeFile = "docker-compose.prod.yml",
  [string]$BackupDir = "backups"
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path -LiteralPath $EnvFile)) {
  throw "Env file not found: $EnvFile. Copy .env.example to .env and set strong passwords first."
}

$backupRoot = Resolve-Path -LiteralPath (New-Item -ItemType Directory -Force -Path $BackupDir)
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$dbFile = Join-Path $backupRoot "sales-intel-db-$stamp.sql"
$minioFileName = "sales-intel-minio-$stamp.tar.gz"

Write-Host "Backing up PostgreSQL to $dbFile"
docker compose --env-file $EnvFile -f $ComposeFile exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB"' | Out-File -FilePath $dbFile -Encoding utf8

Write-Host "Backing up MinIO volume to $minioFileName"
docker run --rm --volumes-from sales-intel-minio-prod -v "${backupRoot}:/backup" alpine sh -c "cd /data && tar czf /backup/$minioFileName ."

Write-Host "Backup completed:"
Write-Host "  Database: $dbFile"
Write-Host "  MinIO:    $(Join-Path $backupRoot $minioFileName)"
