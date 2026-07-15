[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$ArchivePath
)

$ErrorActionPreference = "Stop"
Set-StrictMode -Version Latest

function Stop-WithError {
    param([Parameter(Mandatory = $true)][string]$Message)
    throw $Message
}

$resolvedArchivePath = (Resolve-Path -LiteralPath $ArchivePath -ErrorAction Stop).Path
Add-Type -AssemblyName System.IO.Compression.FileSystem

$forbiddenEntryPattern = '(^|/)(\.git($|/)|\.idea($|/)|\.vscode($|/)|target($|/)|node_modules($|/)|dist($|/)|\.vite($|/)|outputs($|/)|\.env($|\.)|[^/]*\.patch$|[^/]*\.log$)'
$allowedEnvPattern = '(^|/)\.env(\.server)?\.example$|(^|/)frontend/\.env\.example$'
$requiredEntries = @(
    'bay-parfume/.env.example',
    'bay-parfume/.env.server.example',
    'bay-parfume/frontend/.env.example'
)

$archive = [System.IO.Compression.ZipFile]::OpenRead($resolvedArchivePath)
try {
    $entries = @($archive.Entries | ForEach-Object { $_.FullName.Replace('\\', '/') })

    $forbiddenEntries = @(
        $entries | Where-Object {
            $_ -match $forbiddenEntryPattern -and $_ -notmatch $allowedEnvPattern
        }
    )

    if ($forbiddenEntries.Count -gt 0) {
        Stop-WithError ("Forbidden entries found in release archive:`n" + ($forbiddenEntries -join "`n"))
    }

    foreach ($requiredEntry in $requiredEntries) {
        if ($entries -notcontains $requiredEntry) {
            Stop-WithError "Required example configuration is missing: $requiredEntry"
        }
    }
}
finally {
    $archive.Dispose()
}

Write-Host "Release archive verification passed: $resolvedArchivePath"
