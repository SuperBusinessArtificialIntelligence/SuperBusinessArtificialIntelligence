# SBAI 本地/冒烟构建（JDK 17 可执行）
# 信创正式交付请使用 build-xinchuang-jdk21.ps1（必须 JDK 21）
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $root 'sbai-ai-startup'

Write-Host '==> 本地构建（java.version 覆盖为 17，仅供开发/冒烟）'
Push-Location $backend
try {
    & mvn -B "-Djava.version=17" clean package
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
} finally {
    Pop-Location
}
Write-Host '==> 本地构建完成（非信创正式交付物）'
