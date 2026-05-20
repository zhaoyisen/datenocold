param(
    [ValidateSet("debug", "release")]
    [string]$Variant = "debug"
)

$ErrorActionPreference = "Stop"

$Root = Resolve-Path (Join-Path $PSScriptRoot "..")
$BuildGradleFile = Join-Path $Root "app\build.gradle"
$BuildGradleText = Get-Content -Raw -LiteralPath $BuildGradleFile
if ($BuildGradleText -notmatch "versionName\s+'([^']+)'") {
    throw "Cannot read versionName from $BuildGradleFile"
}
$VersionName = $Matches[1]
$GradleBat = Join-Path $Root "build\gradle-8.9\bin\gradle.bat"
$SetupGradle = Join-Path $PSScriptRoot "setup-gradle.ps1"
$SdkRoot = if ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } elseif ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $Root "android-sdk" }
$BuildTools = Join-Path $SdkRoot "build-tools\35.0.0"
$Apksigner = Join-Path $BuildTools "apksigner.bat"
$Aapt = Join-Path $BuildTools "aapt.exe"
$SourceApk = Join-Path $Root "app\build\outputs\apk\$Variant\app-$Variant.apk"
$FinalApk = Join-Path $Root "dist\DateNoCold-$VersionName-$Variant.apk"
$VariantTask = "assemble" + $Variant.Substring(0, 1).ToUpperInvariant() + $Variant.Substring(1)
$env:GRADLE_USER_HOME = Join-Path $Root "build\gradle-user-home"

function Run-Tool {
    param(
        [Parameter(Mandatory = $true)][string]$File,
        [Parameter(Mandatory = $true)][string[]]$Arguments
    )
    & $File @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "$File failed with exit code $LASTEXITCODE"
    }
}

if (-not (Test-Path $GradleBat)) {
    Run-Tool "powershell" @("-ExecutionPolicy", "Bypass", "-File", $SetupGradle)
}

foreach ($Path in @($GradleBat, $Apksigner, $Aapt)) {
    if (-not (Test-Path $Path)) {
        throw "Missing build tool: $Path"
    }
}

Push-Location $Root
try {
    Run-Tool $GradleBat @("--no-daemon", $VariantTask)
} finally {
    Pop-Location
}

if (-not (Test-Path $SourceApk)) {
    throw "Gradle did not create APK: $SourceApk"
}

New-Item -ItemType Directory -Force -Path (Split-Path $FinalApk) | Out-Null
Copy-Item -LiteralPath $SourceApk -Destination $FinalApk -Force

Run-Tool $Apksigner @("verify", "--verbose", $FinalApk)
Run-Tool $Aapt @("dump", "badging", $FinalApk)
Write-Host "APK created: $FinalApk"
