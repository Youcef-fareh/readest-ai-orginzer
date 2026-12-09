$ErrorActionPreference = "Stop"

$dll = Join-Path $PSScriptRoot "bin\Release\net8.0-windows\ReadestThumbnail.comhost.dll"
if (-not (Test-Path $dll)) {
    throw "Thumbnail COM host not found. Build the project first."
}

Write-Host "Registration of the thumbnail COM host is not automatic."
Write-Host "Use a signed MSI and its registry table before production deployment."
