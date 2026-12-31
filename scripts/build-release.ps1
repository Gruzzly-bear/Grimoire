$ErrorActionPreference = 'Stop'

$signingDirectory = Join-Path $env:LOCALAPPDATA 'Grimoire\signing'
$keystorePath = Join-Path $signingDirectory 'grimoire-release.p12'
$passwordPath = Join-Path $signingDirectory 'release-password.dpapi'
if (-not (Test-Path -LiteralPath $keystorePath -PathType Leaf) -or
    -not (Test-Path -LiteralPath $passwordPath -PathType Leaf)) {
    throw 'Release signing is not set up. Run .\scripts\create-release-key.ps1 once first.'
}

$secure = ConvertTo-SecureString (Get-Content -LiteralPath $passwordPath -Raw)
$pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {
    $password = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
}
finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
}

$env:GRIMOIRE_KEYSTORE_PATH = $keystorePath
$env:GRIMOIRE_KEYSTORE_PASSWORD = $password
$env:GRIMOIRE_KEY_ALIAS = 'grimoire'
$env:GRIMOIRE_KEY_PASSWORD = $password
$password = $null
$locationPushed = $false
try {
    Push-Location (Split-Path -Parent $PSScriptRoot)
    $locationPushed = $true
    & .\gradlew.bat --no-daemon :app:assembleRelease
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle release build failed with exit code $LASTEXITCODE"
    }
    Write-Host 'Release APK: app\build\outputs\apk\release\app-release.apk'
}
finally {
    if ($locationPushed) { Pop-Location }
    Remove-Item Env:GRIMOIRE_KEYSTORE_PATH -ErrorAction SilentlyContinue
    Remove-Item Env:GRIMOIRE_KEYSTORE_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:GRIMOIRE_KEY_ALIAS -ErrorAction SilentlyContinue
    Remove-Item Env:GRIMOIRE_KEY_PASSWORD -ErrorAction SilentlyContinue
}
