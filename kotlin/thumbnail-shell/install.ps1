$ErrorActionPreference = "Stop"

$dll = Join-Path $PSScriptRoot "bin\Release\net8.0-windows\ReadestThumbnail.comhost.dll"
if (-not (Test-Path $dll)) {
    throw "Thumbnail COM host not found. Build the project first."
}

$principal = New-Object Security.Principal.WindowsPrincipal(
    [Security.Principal.WindowsIdentity]::GetCurrent()
)
if (-not $principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
    throw "Run this script from an elevated Windows PowerShell."
}

& regsvr32.exe /s $dll
if ($LASTEXITCODE -ne 0) {
    throw "COM host registration failed."
}

$clsid = "{A2B5E5C8-6C64-4A9D-9A19-3A4C6E33B101}"
$handler = "Readest.ThumbnailHandler"

New-Item "HKLM:\SOFTWARE\Classes\$handler" -Force | Out-Null
Set-ItemProperty "HKLM:\SOFTWARE\Classes\$handler" -Name "(default)" -Value "Readest Thumbnail Handler"
New-Item "HKLM:\SOFTWARE\Classes\$handler\CLSID" -Force | Out-Null
Set-ItemProperty "HKLM:\SOFTWARE\Classes\$handler\CLSID" -Name "(default)" -Value $clsid

foreach ($extension in @(".epub", ".pdf", ".mobi", ".azw3", ".fb2", ".cbz")) {
    $shellKey = "HKLM:\SOFTWARE\Microsoft\Windows\CurrentVersion\Explorer\$($extension)ContextMenuHandlers"
    New-Item "HKLM:\SOFTWARE\Classes\$extension\ShellEx\{E357FCCD-A995-4576-B01F-234630154E96}" -Force | Out-Null
    Set-ItemProperty "HKLM:\SOFTWARE\Classes\$extension\ShellEx\{E357FCCD-A995-4576-B01F-234630154E96}" -Name "(default)" -Value $clsid
}

Write-Host "Readest thumbnail COM host and extension handlers registered."
