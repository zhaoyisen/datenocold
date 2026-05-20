$ErrorActionPreference = "Stop"

$Root = Resolve-Path (Join-Path $PSScriptRoot "..")
$SdkRoot = Join-Path $Root "android-sdk"
$CmdlineZip = Join-Path $Root "build\commandlinetools-win.zip"
$CmdlineTemp = Join-Path $Root "build\cmdline-tools-temp"
$CmdlineLatest = Join-Path $SdkRoot "cmdline-tools\latest"
$SdkManager = Join-Path $CmdlineLatest "bin\sdkmanager.bat"

New-Item -ItemType Directory -Force -Path (Split-Path $CmdlineZip), $SdkRoot | Out-Null

if (-not (Test-Path $SdkManager)) {
    $NeedDownload = -not (Test-Path $CmdlineZip) -or ((Get-Item $CmdlineZip).Length -lt 100MB)
    if ($NeedDownload) {
        $Url = "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip"
        $FallbackUrl = "http://redirector.gvt1.com/edgedl/android/repository/commandlinetools-win-11076708_latest.zip"
        Write-Host "Downloading Android command line tools..."
        try {
            Invoke-WebRequest -Uri $Url -OutFile $CmdlineZip
        } catch {
            Write-Host "Primary download failed, trying official redirector fallback..."
            & curl.exe -L -o $CmdlineZip $FallbackUrl
        }
    } else {
        Write-Host "Using existing Android command line tools archive."
    }

    if (Test-Path $CmdlineTemp) {
        Remove-Item -LiteralPath $CmdlineTemp -Recurse -Force
    }
    Expand-Archive -LiteralPath $CmdlineZip -DestinationPath $CmdlineTemp -Force

    New-Item -ItemType Directory -Force -Path (Split-Path $CmdlineLatest) | Out-Null
    if (Test-Path $CmdlineLatest) {
        Remove-Item -LiteralPath $CmdlineLatest -Recurse -Force
    }
    Move-Item -LiteralPath (Join-Path $CmdlineTemp "cmdline-tools") -Destination $CmdlineLatest
}

$env:ANDROID_SDK_ROOT = $SdkRoot
$env:ANDROID_HOME = $SdkRoot

Write-Host "Accepting SDK licenses..."
1..80 | ForEach-Object { "y" } | & $SdkManager --sdk_root=$SdkRoot --licenses | Out-Host

Write-Host "Installing Android platform and build tools..."
& $SdkManager --sdk_root=$SdkRoot "platform-tools" "platforms;android-35" "build-tools;35.0.0"

Write-Host "ANDROID_SDK_ROOT=$SdkRoot"
