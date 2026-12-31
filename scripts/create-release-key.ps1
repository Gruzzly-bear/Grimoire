$ErrorActionPreference = 'Stop'

$signingDirectory = Join-Path $env:LOCALAPPDATA 'Grimoire\signing'
$keystorePath = Join-Path $signingDirectory 'grimoire-release.p12'
$passwordPath = Join-Path $signingDirectory 'release-password.dpapi'
if ((Test-Path -LiteralPath $keystorePath) -or (Test-Path -LiteralPath $passwordPath)) {
    throw "Signing files already exist under $signingDirectory. Do not replace an existing release key."
}

$keytool = (Get-Command keytool -ErrorAction Stop).Source
New-Item -ItemType Directory -Path $signingDirectory -Force | Out-Null
$randomBytes = [byte[]]::new(32)
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $rng.GetBytes($randomBytes) } finally { $rng.Dispose() }
$password = [Convert]::ToBase64String($randomBytes).TrimEnd('=').Replace('+', 'A').Replace('/', 'B')
$env:GRIMOIRE_KEYSTORE_PASSWORD = $password
$env:GRIMOIRE_KEY_PASSWORD = $password

try {
    & $keytool -genkeypair -v -storetype PKCS12 -keystore $keystorePath -alias grimoire -keyalg RSA -keysize 4096 -validity 10000 -dname 'CN=Grimoire, OU=Android, O=Grimoire' -storepass:env GRIMOIRE_KEYSTORE_PASSWORD -keypass:env GRIMOIRE_KEY_PASSWORD
    if ($LASTEXITCODE -ne 0) {
        throw "keytool failed with exit code $LASTEXITCODE"
    }
    ConvertTo-SecureString $password -AsPlainText -Force |
        ConvertFrom-SecureString |
        Set-Content -LiteralPath $passwordPath -NoNewline
    Write-Host "Signing key created: $keystorePath"
    Write-Host "Password file (encrypted to this Windows account): $passwordPath"
    Write-Host 'Back up both files securely. Do not add them to GitHub.'
}
finally {
    Remove-Item Env:GRIMOIRE_KEYSTORE_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:GRIMOIRE_KEY_PASSWORD -ErrorAction SilentlyContinue
    $password = $null
    [Array]::Clear($randomBytes, 0, $randomBytes.Length)
}
