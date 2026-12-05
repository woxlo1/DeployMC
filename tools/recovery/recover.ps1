#Requires -Version 5.1
param(
  [Parameter(Mandatory=$true)][string]$SourceFile,
  [Parameter(Mandatory=$true)][string]$Target,
  [Parameter(Mandatory=$true)][ValidatePattern('^[0-9a-f]{64}$')][string]$ExpectedSha256,
  [Parameter(Mandatory=$true)][string]$BackupDir
)
$ErrorActionPreference = 'Stop'
# Offline one-file recovery. No DeployMC/Java/plugin/network/eval/secrets/restart/ack.
# Server and every supervisor must already be stopped by the operator.

if (-not (Test-Path -LiteralPath $SourceFile -PathType Leaf)) { throw 'UNKNOWN source missing' }
if (-not (Test-Path -LiteralPath $Target -PathType Leaf)) { throw 'UNKNOWN target missing' }
if ((Get-Item -LiteralPath $SourceFile -Force).LinkType) { throw 'UNKNOWN source link' }
if ((Get-Item -LiteralPath $Target -Force).LinkType) { throw 'UNKNOWN target link' }

$sourceHash = (Get-FileHash -LiteralPath $SourceFile -Algorithm SHA256).Hash.ToLowerInvariant()
if ($sourceHash -ne $ExpectedSha256) { throw 'UNKNOWN source hash mismatch' }

New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
if ((Get-Item -LiteralPath $BackupDir -Force).LinkType) { throw 'UNKNOWN backup link' }
$backupFile = Join-Path $BackupDir (([IO.Path]::GetFileName($Target)) + '.before-recovery')
[IO.File]::Copy($Target, $backupFile, $true)
$targetBefore = (Get-FileHash -LiteralPath $Target -Algorithm SHA256).Hash.ToLowerInvariant()
$backupHash = (Get-FileHash -LiteralPath $backupFile -Algorithm SHA256).Hash.ToLowerInvariant()
if ($backupHash -ne $targetBefore) { throw 'UNKNOWN backup mismatch' }

$temp = Join-Path (Split-Path -Parent $Target) ('.recover.' + [Guid]::NewGuid().ToString('N') + '.tmp')
try {
  [IO.File]::Copy($SourceFile, $temp, $false)
  if ((Get-FileHash -LiteralPath $temp -Algorithm SHA256).Hash.ToLowerInvariant() -ne $ExpectedSha256) { throw 'UNKNOWN staged hash mismatch' }
  if (Test-Path -LiteralPath $Target -PathType Leaf) {
    [IO.File]::Replace($temp, $Target, ($backupFile + '.replace'))
  } else {
    [IO.File]::Move($temp, $Target)
  }
  if ((Get-FileHash -LiteralPath $Target -Algorithm SHA256).Hash.ToLowerInvariant() -ne $ExpectedSha256) { throw 'UNKNOWN target hash mismatch' }
} finally {
  if (Test-Path -LiteralPath $temp -PathType Leaf) { [IO.File]::Delete($temp) }
}

Write-Output 'recovered; SHA-256 verified; no restart; no safe-state acknowledgment; no ROLLED_BACK claim'
