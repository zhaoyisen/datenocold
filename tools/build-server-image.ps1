param(
    [string]$Repository = "datenocold-server",
    [string]$Tag = "",
    [switch]$Latest,
    [switch]$Save
)

$ErrorActionPreference = "Stop"

$Root = Resolve-Path (Join-Path $PSScriptRoot "..")
$PomPath = Join-Path $Root "server\pom.xml"
$Pom = [xml](Get-Content -Raw -LiteralPath $PomPath)
$Version = $Pom.project.version
if ([string]::IsNullOrWhiteSpace($Tag)) {
    $Tag = $Version
}

$Image = "${Repository}:${Tag}"
$Dockerfile = Join-Path $Root "server\Dockerfile"
$Context = Join-Path $Root "server"

docker build --pull -t $Image -f $Dockerfile $Context
if ($LASTEXITCODE -ne 0) {
    throw "docker build failed with exit code $LASTEXITCODE"
}

if ($Latest) {
    docker tag $Image "${Repository}:latest"
    if ($LASTEXITCODE -ne 0) {
        throw "docker tag failed with exit code $LASTEXITCODE"
    }
}

if ($Save) {
    $Dist = Join-Path $Root "dist"
    New-Item -ItemType Directory -Force -Path $Dist | Out-Null
    $TarPath = Join-Path $Dist "${Repository}-${Tag}.tar"
    docker save -o $TarPath $Image
    if ($LASTEXITCODE -ne 0) {
        throw "docker save failed with exit code $LASTEXITCODE"
    }
    Write-Host "Docker image tar created: $TarPath"
}

Write-Host "Docker image created: $Image"
