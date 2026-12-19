# Run after installing Android Studio, SDK Platform 35 and Build Tools.
# Downloads the official Gradle 8.9 distribution only if Gradle 8.9 is not already cached.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$jdk = Join-Path $env:ProgramFiles 'Android\Android Studio\jbr'
if (-not $env:JAVA_HOME -and (Test-Path "$jdk\bin\java.exe")) { $env:JAVA_HOME = $jdk }
if (-not $env:JAVA_HOME -and -not (Get-Command java -ErrorAction SilentlyContinue)) {
    throw 'Install Android Studio or JDK 17 and set JAVA_HOME.'
}
if (-not $env:ANDROID_HOME -and -not $env:ANDROID_SDK_ROOT) {
    $defaultSdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
    if (-not (Test-Path $defaultSdk)) { throw 'Android SDK not found. Install it in Android Studio, or set ANDROID_HOME.' }
    $env:ANDROID_HOME = $defaultSdk
}
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { $env:ANDROID_SDK_ROOT }
if (-not (Test-Path (Join-Path $sdk 'platforms\android-35\android.jar'))) {
    throw 'Install Android SDK Platform 35 in Android Studio > SDK Manager.'
}
$cache = Join-Path $env:LOCALAPPDATA 'PocketArcade\gradle'
$gradle = Join-Path $cache 'gradle-8.9\bin\gradle.bat'
if (-not (Test-Path $gradle)) {
    New-Item -Path $cache -ItemType Directory -Force | Out-Null
    $zip = Join-Path $cache 'gradle-8.9-bin.zip'
    $url = 'https://services.gradle.org/distributions/gradle-8.9-bin.zip'
    Invoke-WebRequest -Uri $url -OutFile $zip -UseBasicParsing
    $expected = (Invoke-WebRequest -Uri "$url.sha256" -UseBasicParsing).Content.Trim().Split()[0]
    $actual = (Get-FileHash $zip -Algorithm SHA256).Hash
    if ($actual -ne $expected) { throw 'Gradle download checksum mismatch.' }
    Expand-Archive -Path $zip -DestinationPath $cache -Force
    Remove-Item $zip
}
& $gradle --no-daemon assembleDebug
if ($LASTEXITCODE -ne 0) { throw 'APK build failed. Check Gradle output.' }
$apk = Join-Path $PSScriptRoot 'app\build\outputs\apk\debug\app-debug.apk'
Write-Host "APK created: $apk" -ForegroundColor Green
