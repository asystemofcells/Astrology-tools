# Windows (run on Windows; the build downloads WiX itself): builds the .msi and signs it if a certificate is given.
#   $env:WIN_CERT_PFX="C:\path\cert.pfx"; $env:WIN_CERT_PASSWORD="..."; .\apps\packaging\build-windows.ps1 panchang
# Without the certificate it builds an .msi whose name says UNSIGNED (Windows SmartScreen will warn). See docs/release.md. Output: dist\
param([Parameter(Mandatory=$true)][ValidateSet("panchang","workbench")]$App)
$ErrorActionPreference = "Stop"
$root = Resolve-Path "$PSScriptRoot\..\.."; Set-Location $root
.\gradlew.bat ":apps:${App}:createDistributable" ":apps:${App}:packageMsi"; if ($LASTEXITCODE) { exit $LASTEXITCODE }
$msi = Get-ChildItem "apps\$App\build\compose\binaries\main\msi\*.msi" | Select-Object -First 1; $mark = "-UNSIGNED"
if ($env:WIN_CERT_PFX) {
  $signtool = Get-Command signtool -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source
  if (-not $signtool) { $signtool = Get-ChildItem "${env:ProgramFiles(x86)}\Windows Kits\10\bin\*\x64\signtool.exe" | Sort-Object FullName | Select-Object -Last 1 -ExpandProperty FullName }
  & $signtool sign /f $env:WIN_CERT_PFX /p $env:WIN_CERT_PASSWORD /tr http://timestamp.digicert.com /td sha256 /fd sha256 $msi.FullName; if ($LASTEXITCODE) { exit $LASTEXITCODE }
  $mark = ""
} else { Write-Warning "UNSIGNED: WIN_CERT_PFX is not set." }
New-Item -ItemType Directory -Force dist | Out-Null; $out = "$($msi.BaseName)-windows-x64$mark.msi"; Copy-Item $msi.FullName "dist\$out"
"$((Get-FileHash "dist\$out" -Algorithm SHA256).Hash.ToLower())  $out" | Out-File -Encoding ascii "dist\$out.sha256"; Get-ChildItem dist
