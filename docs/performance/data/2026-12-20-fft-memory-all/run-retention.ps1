param([string]$OutputDirectory = $PSScriptRoot)
$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..\..')).Path
Set-Location $projectRoot
New-Item -ItemType Directory -Force $OutputDirectory | Out-Null
$work = Join-Path ([System.IO.Path]::GetTempPath()) ('fft-retention-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Force $work | Out-Null
$repo = Join-Path $env:USERPROFILE '.m2\repository'
$cp = "target\classes;$repo\org\slf4j\slf4j-api\2.0.9\slf4j-api-2.0.9.jar"
& javac -encoding UTF-8 -cp $cp -d $work docs/performance/data/2026-12-20-fft-memory-all/FFTRetainedArraysProbe.java
if ($LASTEXITCODE -ne 0) { throw 'Probe compilation failed' }
$out = Join-Path $OutputDirectory 'retained-double-arrays.csv'
'implementation,size,workers,before_arrays,before_bytes,after_arrays,after_bytes,delta_arrays,delta_bytes' | Set-Content -Encoding utf8 $out
foreach ($size in @(1,2,4,8,16,32,64,128,256,512,1024,2048,4096,8192,16384,32768,65536,131072)) {
    foreach ($threads in @(1,4)) {
        $types = if ($size -in @(1,2,4,131072)) { @('base') } else { @('base','optimized') }
        foreach ($type in $types) {
            $result = & java -cp "$work;$cp" FFTRetainedArraysProbe $type $size $threads 2>&1
            if ($LASTEXITCODE -ne 0) { throw "Probe failed: $type $size $threads`n$result" }
            $row = @($result | Where-Object { "$_" -match '^(base|optimized),\d+,\d+,' })
            if ($row.Count -ne 1) { throw "Missing or ambiguous probe result: $type $size $threads`n$result" }
            $row[0] | Add-Content -Encoding utf8 $out
        }
    }
    Write-Output "Completed retention size=$size $(Get-Date -Format o)"
}
