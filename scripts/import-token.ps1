# Phone port: the Windows version of import-token.sh. Run it yourself in PowerShell, with the phone on USB.
# It asks for your Muse SDK token without showing it, hands it to the app on the phone, and the app stores it
# encrypted and deletes the handover file. The token never appears on screen, in history or in a file here.
$ErrorActionPreference = 'Stop'
$Pkg = 'dev.cameronpak.muser1'
$Adb = if ($env:ADB) { $env:ADB } else { 'adb' }

$secure = Read-Host 'Muse SDK token (from gadgets.muse.ai/settings/sdk-tokens)' -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try { $token = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
if ([string]::IsNullOrWhiteSpace($token)) { throw 'Nothing entered.' }

# The app trims the line break PowerShell adds.
$token | & $Adb shell "run-as $Pkg sh -c 'umask 077; mkdir -p files; cat > files/pending-sdk-token'"
Remove-Variable token, secure

# Going to the home screen and back makes the app read the token. Never force-stop the app.
& $Adb shell input keyevent KEYCODE_HOME | Out-Null; Start-Sleep -Seconds 1
& $Adb shell am start -n "$Pkg/.MainActivity" | Out-Null; Start-Sleep -Seconds 3
& $Adb shell "run-as $Pkg sh -c 'test ! -e files/pending-sdk-token && test -s no_backup/credentials.enc'"
if ($LASTEXITCODE -eq 0) {
    Write-Host 'Token stored on the phone. Next: pair from the Muse app on your main phone.'
} else {
    throw 'The app has not picked the token up yet. Open Muse on the phone and run this again.'
}
