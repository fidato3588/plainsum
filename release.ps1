# Builds the signed app: release\plainsum.apk to share or publish on GitHub, and
# release\plainsum.aab for Google Play.
# The first run creates your signing key. Back up that file and remember its password:
# without them you can't update the app for people who already have it.
param([string]$KeyFile = "$HOME\plainsum-upload.jks")
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$java = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { Split-Path (Split-Path (Get-Command java).Source) }
$typed = -not $env:PLAINSUM_PASSWORD
try {
    if ($typed) {
        $new = -not (Test-Path $KeyFile)
        $prompt = if ($new) { 'Choose a password for your new signing key (6 or more characters)' } else { 'Signing key password' }
        $first = [Net.NetworkCredential]::new('', (Read-Host $prompt -AsSecureString)).Password
        if ($new) {
            $again = [Net.NetworkCredential]::new('', (Read-Host 'Type it again' -AsSecureString)).Password
            if ($first -cne $again) { throw 'The passwords do not match. Run the script again.' }
        }
        if ($first.Length -lt 6) { throw 'The password needs 6 or more characters.' }
        $env:PLAINSUM_PASSWORD = $first
    }
    $env:PLAINSUM_KEYSTORE = $KeyFile

    if (-not (Test-Path $KeyFile)) {
        & "$java\bin\keytool.exe" -genkeypair -keystore $KeyFile -alias upload -keyalg RSA -keysize 4096 -validity 10000 `
            -dname 'CN=Plainsum' -storepass:env PLAINSUM_PASSWORD
        if ($LASTEXITCODE -ne 0) { throw 'Could not create the signing key.' }
    }

    $gradle = if (Test-Path 'C:\Android\gradle-9.6.1\bin\gradle.bat') { 'C:\Android\gradle-9.6.1\bin\gradle.bat' } else { '.\gradlew.bat' }
    # A short build path avoids Windows' path length limit. No configuration cache, so the password is never stored.
    $options = @('--no-configuration-cache', '--console=plain', '-q')
    $outputs = 'app\build\outputs'
    if (Test-Path 'C:\Android\plainsum-init.gradle.kts') {
        $options += '-I', 'C:\Android\plainsum-init.gradle.kts'
        $outputs = 'C:\Android\plainsum-build\app\outputs'
    }
    & $gradle @options ':app:assembleRelease' ':app:bundleRelease'
    if ($LASTEXITCODE -ne 0) { throw 'The build failed. If it mentions the keystore, check the password.' }

    New-Item -ItemType Directory -Force release | Out-Null
    Copy-Item "$outputs\apk\release\app-release.apk" release\plainsum.apk -Force
    Copy-Item "$outputs\bundle\release\app-release.aab" release\plainsum.aab -Force
    'Done: release\plainsum.apk and release\plainsum.aab'
    "Signing key: $KeyFile (keep a backup)"
} finally {
    if ($typed) { Remove-Item Env:PLAINSUM_PASSWORD -ErrorAction SilentlyContinue }
}
