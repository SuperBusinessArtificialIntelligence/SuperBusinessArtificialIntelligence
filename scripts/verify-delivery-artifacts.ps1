# 校验 SBAI 交付 JAR 包名与启动类
param(
    [Parameter(Mandatory = $true)][string]$JarPath
)

$ErrorActionPreference = 'Stop'
if (-not (Test-Path -LiteralPath $JarPath)) {
    Write-Error "JAR 不存在: $JarPath"
    exit 1
}

Write-Host "==> 校验 $JarPath"
$tmp = Join-Path $env:TEMP ("sbai-jar-verify-" + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $tmp | Out-Null
try {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [System.IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
    try {
        $entries = $zip.Entries | ForEach-Object { $_.FullName }

        $startClass = $entries | Where-Object { $_ -eq 'META-INF/MANIFEST.MF' }
        $manifestEntry = $zip.Entries | Where-Object { $_.FullName -eq 'META-INF/MANIFEST.MF' }
        $reader = New-Object System.IO.StreamReader($manifestEntry.Open())
        $manifest = $reader.ReadToEnd()
        $reader.Dispose()
        Write-Host '---- MANIFEST ----'
        Write-Host $manifest

        # 旧交付包（历史遗留 jar）内的包名为 com/sbi/*，与本仓库重命名后的 com/sbai 无关，故此处按字面量校验
        $hasOldPackage = $entries | Where-Object { $_ -like 'com/sbi/*' } | Select-Object -First 5
        # fat jar 内入口类位于 BOOT-INF/classes/ 下，需带前缀通配
        $hasNewPackage = $entries | Where-Object { $_ -like '*ai/businessintelligence/SbaiApplication.class' } | Select-Object -First 1

        $fail = $false
        if ($manifest -notmatch 'Start-Class:\s*ai\.businessintelligence\.SbaiApplication') {
            Write-Host '[FAIL] Start-Class 不是 ai.businessintelligence.SbaiApplication'
            $fail = $true
        } else {
            Write-Host '[OK] Start-Class 正确'
        }
        if (-not $hasNewPackage) {
            Write-Host '[FAIL] 未找到 ai/businessintelligence/SbaiApplication.class'
            $fail = $true
        } else {
            Write-Host '[OK] 新包名入口类存在'
        }
        if ($hasOldPackage) {
            Write-Host '[FAIL] 仍包含旧包 com/sbi/*:'
            $hasOldPackage | ForEach-Object { Write-Host "       $_" }
            $fail = $true
        } else {
            Write-Host '[OK] 不含 com/sbi/* 旧包'
        }

        if ($fail) { exit 1 }
        Write-Host '[PASS] 产物校验通过'
        exit 0
    } finally {
        $zip.Dispose()
    }
} finally {
    Remove-Item -Recurse -Force $tmp -ErrorAction SilentlyContinue
}
