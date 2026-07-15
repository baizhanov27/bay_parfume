[CmdletBinding()]
param(
    [string]$OutputDirectory = "outputs",
    [string]$ArchiveName = "bay-parfume-release.zip"
)

$ErrorActionPreference = "Stop"
Set-StrictMode -Version Latest

function Stop-WithError {
    param([Parameter(Mandatory = $true)][string]$Message)
    throw $Message
}

if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
    Stop-WithError "git is required"
}

$repositoryRoot = (& git rev-parse --show-toplevel 2>$null)
if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($repositoryRoot)) {
    Stop-WithError "Run this script from inside the BAY Parfume git repository"
}

$repositoryRoot = $repositoryRoot.Trim()
Push-Location $repositoryRoot
try {
    $changes = (& git status --porcelain)
    if ($LASTEXITCODE -ne 0) {
        Stop-WithError "Unable to read git working tree status"
    }
    if ($changes) {
        Stop-WithError "Working tree is not clean. Commit or stash changes before creating a release archive"
    }

    $outputDirectoryPath = Join-Path $repositoryRoot $OutputDirectory
    New-Item -ItemType Directory -Force -Path $outputDirectoryPath | Out-Null

    $outputPath = Join-Path $outputDirectoryPath $ArchiveName
    if (Test-Path $outputPath) {
        Remove-Item -Force $outputPath
    }

    & git archive --format=zip --output=$outputPath --prefix=bay-parfume/ HEAD
    if ($LASTEXITCODE -ne 0) {
        Stop-WithError "git archive failed"
    }

    & (Join-Path $repositoryRoot "scripts/verify-release-archive.ps1") -ArchivePath $outputPath
    if ($LASTEXITCODE -ne 0) {
        Stop-WithError "Release archive verification failed"
    }

    Write-Host "Created verified release archive: $outputPath"
}
finally {
    Pop-Location
}
