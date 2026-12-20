param([string]$OutputDirectory = $PSScriptRoot)
$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..\..')).Path
Set-Location $projectRoot
New-Item -ItemType Directory -Force $OutputDirectory | Out-Null
$repo = Join-Path $env:USERPROFILE '.m2\repository'
$cp = @('target\test-classes', 'target\classes',
    "$repo\org\openjdk\jmh\jmh-core\1.37\jmh-core-1.37.jar",
    "$repo\net\sf\jopt-simple\jopt-simple\5.0.4\jopt-simple-5.0.4.jar",
    "$repo\org\apache\commons\commons-math3\3.6.1\commons-math3-3.6.1.jar",
    "$repo\org\slf4j\slf4j-api\2.0.9\slf4j-api-2.0.9.jar") -join ';'
$sizes = '8,16,32,64,128,256,512,1024,2048,4096,8192,16384,32768,65536'
foreach ($threads in @(1, 4)) {
    foreach ($type in @('dedicated', 'fallback')) {
        $pattern = if ($type -eq 'dedicated') { 'FFTOptimizedSizesBenchmark.benchmark.*' } else { 'FFTOptimizedSizesBenchmark.benchmarkBase.*' }
        $selected = if ($type -eq 'dedicated') { $sizes } else { '1,2,4,131072' }
        $prefix = Join-Path $OutputDirectory "$type-$threads"
        Write-Output "Starting $type threads=$threads $(Get-Date -Format o)"
        & java -cp $cp org.openjdk.jmh.Main $pattern -p "size=$selected" -t $threads -f 2 -wi 2 -i 3 -w 200ms -r 200ms -prof gc -foe true -rf json -rff "$prefix.json" *> "$prefix.txt"
        if ($LASTEXITCODE -ne 0) { throw "JMH failed: $type threads=$threads" }
        Write-Output "Completed $type threads=$threads $(Get-Date -Format o)"
    }
}
foreach ($threads in @(1, 4)) {
    $prefix = Join-Path $OutputDirectory "dedicated-long-$threads"
    Write-Output "Starting longer warmup threads=$threads $(Get-Date -Format o)"
    & java -cp $cp org.openjdk.jmh.Main 'FFTOptimizedSizesBenchmark.benchmarkOptimized.*' -p 'size=4096,8192,16384,32768,65536' -t $threads -f 2 -wi 4 -i 4 -w 500ms -r 500ms -prof gc -foe true -rf json -rff "$prefix.json" *> "$prefix.txt"
    if ($LASTEXITCODE -ne 0) { throw "Longer JMH failed: threads=$threads" }
    Write-Output "Completed longer warmup threads=$threads $(Get-Date -Format o)"
}
