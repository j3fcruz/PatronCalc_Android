# Creates the Play upload keystore and keystore.properties (both git-ignored).
# Run from the project root:  powershell -ExecutionPolicy Bypass -File .\scripts\make-keystore.ps1
$ErrorActionPreference = "Stop"
$ks = Join-Path $PWD "patroncalc-release.jks"
if (Test-Path $ks) { throw "$ks already exists. Refusing to overwrite a signing key." }

$keytool = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin\keytool.exe" } else { "keytool" }
Write-Host "keytool will prompt for the keystore password, key password and your name/organisation."
Write-Host "Suggested: CN=Marco Polo, O=PatronhubDevs IT Services, C=PH"
& $keytool -genkeypair -v -keystore $ks -alias patroncalc -keyalg RSA -keysize 4096 -validity 10000
if ($LASTEXITCODE -ne 0) { throw "keytool failed" }

function Read-Plain($prompt) {
    $s = Read-Host $prompt -AsSecureString
    [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s))
}
$sp = Read-Plain "Re-enter the keystore password (for keystore.properties)"
$kp = Read-Plain "Re-enter the key password (same as above if you pressed Enter at keytool)"
$props = "storeFile=patroncalc-release.jks`nstorePassword=$sp`nkeyAlias=patroncalc`nkeyPassword=$kp`n"
[IO.File]::WriteAllText((Join-Path $PWD "keystore.properties"), $props)
Write-Host "`nDONE. BACK UP patroncalc-release.jks AND the passwords somewhere safe (offline)."
Write-Host "Then build:  .\gradlew bundleRelease   ->  app\build\outputs\bundle\release\app-release.aab"
