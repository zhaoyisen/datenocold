$ErrorActionPreference = "Stop"

$Root = Resolve-Path (Join-Path $PSScriptRoot "..")
$GradleVersion = "8.9"
$GradleDir = Join-Path $Root "build\gradle-$GradleVersion"
$GradleBat = Join-Path $GradleDir "bin\gradle.bat"
$ZipPath = Join-Path $Root "build\gradle-$GradleVersion-bin.zip"
$Url = "https://services.gradle.org/distributions/gradle-$GradleVersion-bin.zip"

if (Test-Path $GradleBat) {
    Write-Host "Gradle already exists: $GradleBat"
    exit 0
}

New-Item -ItemType Directory -Force -Path (Join-Path $Root "build") | Out-Null

if (-not (Test-Path $ZipPath)) {
    Write-Host "Downloading Gradle $GradleVersion..."
    if ($env:HTTPS_PROXY) {
        curl.exe -L -x $env:HTTPS_PROXY -o $ZipPath $Url
    } elseif ($env:HTTP_PROXY) {
        curl.exe -L -x $env:HTTP_PROXY -o $ZipPath $Url
    } else {
        curl.exe -L -o $ZipPath $Url
    }
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to download Gradle."
    }
}

Write-Host "Extracting Gradle..."
Expand-Archive -LiteralPath $ZipPath -DestinationPath (Join-Path $Root "build") -Force

if (-not (Test-Path $GradleBat)) {
    throw "Gradle extraction failed: $GradleBat"
}

Write-Host "Gradle ready: $GradleBat"
