# Windows (run on Windows with WiX Toolset 3.x on PATH): builds the .msi and signs it if a certificate is given.
#   $env:WIN_CERT_PFX="C:\path\cert.pfx"; $env:WIN_CERT_PASSWORD="..."; .\apps\packaging\build-windows.ps1 panchang
# Without the certificate it builds an UNSIGNED .msi (Windows SmartScreen will warn). See docs/release.md.
param([Parameter(Mandatory=$true)][ValidateSet("panchang","workbench")]$App)
$ErrorActionPreference = "Stop"
$root = Resolve-Path "$PSScriptRoot\..\.."; Set-Location $root
.\gradlew.bat ":apps:${App}:packageMsi"
$msi = Get-ChildItem "apps\$App\build\compose\binaries\main\msi\*.msi" | Select-Object -First 1
if ($env:WIN_CERT_PFX) { & signtool sign /f $env:WIN_CERT_PFX /p $env:WIN_CERT_PASSWORD /tr http://timestamp.digicert.com /td sha256 /fd sha256 $msi.FullName } else { Write-Warning "UNSIGNED: WIN_CERT_PFX is not set." }
$msi.FullName
