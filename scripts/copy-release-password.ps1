$ErrorActionPreference = 'Stop'
$passwordPath = Join-Path $env:LOCALAPPDATA 'Grimoire\signing\release-password.dpapi'
if (-not (Test-Path -LiteralPath $passwordPath -PathType Leaf)) {
    throw 'Release signing password file was not found for this Windows account.'
}

$secure = ConvertTo-SecureString (Get-Content -LiteralPath $passwordPath -Raw)
$pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {
    $password = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
    Set-Clipboard -Value $password
    Write-Host 'Release signing password copied to the clipboard. Paste it into your password manager now.'
}
finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
    $password = $null
}
