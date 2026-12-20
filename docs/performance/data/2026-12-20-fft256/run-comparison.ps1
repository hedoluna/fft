param(
    [string]$BaselineCommit = '38da935',
    [string]$OutputDirectory = $PSScriptRoot
)
$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..\..')).Path
Set-Location $projectRoot
$tempDir = Join-Path ([System.IO.Path]::GetTempPath()) ('fft256-ab-' + [guid]::NewGuid().ToString('N'))
$sourceDir = Join-Path $tempDir 'src\com\fft\optimized'
$baselineDir = Join-Path $tempDir 'baseline'
New-Item -ItemType Directory -Force -Path $sourceDir, $baselineDir, $OutputDirectory | Out-Null
$source = Join-Path $sourceDir 'FFTOptimized256.java'
& git show "${BaselineCommit}:src/main/java/com/fft/optimized/FFTOptimized256.java" | Set-Content -Encoding utf8 $source
if ($LASTEXITCODE -ne 0) { throw 'Could not read baseline source' }
& javac -encoding UTF-8 -cp target/classes -d $baselineDir $source
if ($LASTEXITCODE -ne 0) { throw 'Baseline compilation failed' }
$repo = Join-Path $env:USERPROFILE '.m2\repository'
$classpath = @(
    (Join-Path $projectRoot 'target\test-classes'),
    (Join-Path $projectRoot 'target\classes'),
    (Join-Path $repo 'org\openjdk\jmh\jmh-core\1.37\jmh-core-1.37.jar'),
    (Join-Path $repo 'net\sf\jopt-simple\jopt-simple\5.0.4\jopt-simple-5.0.4.jar'),
    (Join-Path $repo 'org\apache\commons\commons-math3\3.6.1\commons-math3-3.6.1.jar'),
    (Join-Path $repo 'org\slf4j\slf4j-api\2.0.9\slf4j-api-2.0.9.jar')
) -join ';'
foreach ($scenario in @('real-1', 'complex-1', 'complex-4', 'real-4')) {
    $parts = $scenario.Split('-')
    $benchmark = if ($parts[0] -eq 'real') { 'benchmarkOptimizedReal' } else { 'benchmarkOptimized' }
    foreach ($run in @('base1', 'candidate1', 'candidate2', 'base2')) {
        $runClasspath = if ($run.StartsWith('base')) { "$baselineDir;$classpath" } else { $classpath }
        $prefix = Join-Path $OutputDirectory "$scenario-$run"
        Write-Output "Starting $scenario $run $(Get-Date -Format o)"
        & java -cp $runClasspath org.openjdk.jmh.Main "FFTOptimizedSizesBenchmark.$benchmark`$" -p size=256 -t $parts[1] -f 2 -wi 4 -i 6 -w 500ms -r 500ms -prof gc -rf json -rff "$prefix.json" *> "$prefix.log"
        if ($LASTEXITCODE -ne 0) { throw "JMH failed: $scenario $run" }
        Write-Output "Completed $scenario $run $(Get-Date -Format o)"
    }
}
