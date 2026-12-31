$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

if (-not (Test-Path "keystore.properties")) {
    Write-Host "ERROR: android/keystore.properties not found." -ForegroundColor Red
    Write-Host "1. Generate your upload keystore using keytool (see docs/PLAY_STORE_PUBLISHING_GUIDE.md)."
    Write-Host "2. Copy keystore.properties.example to keystore.properties and fill in your passwords."
    exit 1
}

$env:JAVA_HOME = "C:\Users\kaipu\.jdks\jbr-21.0.11"
$gradle = "C:\Users\kaipu\.gradle\wrapper\dists\gradle-8.10.2-bin\a04bxjujx95o3nb99gddekhwo\gradle-8.10.2\bin\gradle.bat"
& $gradle testDebugUnitTest bundleRelease --offline --no-daemon

$aab = Join-Path $env:LOCALAPPDATA "AglaKadamBuild\app\outputs\bundle\release\app-release.aab"
if (Test-Path $aab) {
    Write-Host "Signed Release AAB ready: $aab" -ForegroundColor Green
}
