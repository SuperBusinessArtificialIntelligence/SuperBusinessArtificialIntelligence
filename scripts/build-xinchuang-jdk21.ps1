# SBAI 信创交付包构建脚本（JDK 21）
# 用法（在仓库根目录或本目录执行）:
#   powershell -ExecutionPolicy Bypass -File scripts/build-xinchuang-jdk21.ps1
# 前置：
#   1) 本机已安装 JDK 21，并将 JAVA_HOME 指向 JDK 21
#   2) Maven 可用（mvn -version 显示 Java 21）
# 产物校验：
#   Start-Class 必须为 ai.businessintelligence.SbaiApplication
#   JAR 内不得包含 com/sbi/ 业务类（历史遗留包名）

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $root 'sbai-ai-startup'
$deployBackend = Join-Path $root 'xinchuang\deploy\backend'
$verifyScript = Join-Path $PSScriptRoot 'verify-delivery-artifacts.ps1'

Write-Host '==> 检查 Java 版本'
$javaVersion = & java -version 2>&1 | Out-String
Write-Host $javaVersion
if ($javaVersion -notmatch 'version "21') {
    Write-Error '当前 JAVA_HOME/java 不是 JDK 21。信创正式交付必须使用 JDK 21 构建。请安装 Temurin/龙蜥/毕昇 JDK 21 后重试。'
    exit 2
}

Write-Host '==> Maven 构建（release=21）'
Push-Location $backend
try {
    & mvn -B -DskipTests=false "-Djava.version=21" clean package
    if ($LASTEXITCODE -ne 0) { throw "mvn package 失败，exit=$LASTEXITCODE" }
} finally {
    Pop-Location
}

$jar = Get-ChildItem (Join-Path $backend 'target') -Filter '*.jar' |
    Where-Object { $_.Name -notlike '*-sources.jar' -and $_.Name -notlike '*-javadoc.jar' } |
    Sort-Object Length -Descending |
    Select-Object -First 1
if (-not $jar) { throw '未找到构建产物 JAR' }
Write-Host "==> 构建产物: $($jar.FullName) ($([math]::Round($jar.Length/1MB,1)) MB)"

Write-Host '==> 产物校验'
& $verifyScript -JarPath $jar.FullName
if ($LASTEXITCODE -ne 0) { throw '产物校验未通过' }

Write-Host '==> 同步到 xinchuang/deploy/backend'
New-Item -ItemType Directory -Force -Path $deployBackend | Out-Null
Copy-Item -Force $jar.FullName (Join-Path $deployBackend 'sbai-backend.jar')
$hash = (Get-FileHash -Algorithm SHA256 -LiteralPath $jar.FullName).Hash
Set-Content -LiteralPath (Join-Path $deployBackend 'sbai-backend.jar.sha256') -Value $hash -Encoding ascii
$meta = @(
    "built_at=$(Get-Date -Format o)"
    "java_version=21"
    "start_class=ai.businessintelligence.SbaiApplication"
    "sha256=$hash"
    "source_jar=$($jar.Name)"
) -join "`n"
Set-Content -LiteralPath (Join-Path $deployBackend 'BUILD_INFO.txt') -Value $meta -Encoding utf8
Write-Host "==> SHA256: $hash"
Write-Host '==> 完成。正式交付请同时归档 BUILD_INFO.txt 与 sha256。'
