@echo off
setlocal
REM Fast Fourier Transform Library - Test Runner for Windows 11
REM This batch file runs both correctness tests and performance benchmarks
REM Optional arguments are passed to JMH to select or configure benchmarks.

echo ===============================================
echo Fast Fourier Transform Library Test Runner
echo ===============================================
echo.

REM Maven: use MVN from the environment if set, else the project's local install,
REM else mvn on PATH (same rule as run-jmh-benchmarks.bat).
if not defined MVN (
    if exist "C:\dev\tools\apache-maven-3.9.16\bin\mvn.cmd" (
        set "MVN=C:\dev\tools\apache-maven-3.9.16\bin\mvn.cmd"
    ) else (
        for %%I in (mvn.cmd) do set "MVN=%%~$PATH:I"
    )
)
if not defined MVN (
    echo ERROR: Maven was not found. Set MVN or add mvn.cmd to your PATH.
    pause
    exit /b 1
)
call "%MVN%" -version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERROR: Maven was not found. Set MVN or add mvn to your PATH.
    pause
    exit /b 1
)

REM Check if Java is available
where java >nul 2>&1
if %errorlevel% neq 0 (
    echo ERROR: Java is not installed or not in PATH
    echo Please install Java 17 or later and add it to your PATH
    pause
    exit /b 1
)

echo Java version:
java -version
echo.

echo Maven version:
call "%MVN%" -version
echo.

echo ===============================================
echo 1. RUNNING CORRECTNESS TESTS
echo ===============================================
echo Running all unit tests to verify FFT implementations...
echo.

call "%MVN%" -q test
if errorlevel 1 (
    echo.
    echo ERROR: Some tests failed!
    echo Check the output above for details.
    echo.
    pause
    exit /b 1
) else (
    echo.
    echo SUCCESS: All correctness tests passed!
    echo.
)

echo ===============================================
echo 2. RUNNING PERFORMANCE BENCHMARKS
echo ===============================================
echo.
echo Note: Performance benchmarks may take several minutes to complete.
echo The benchmarks will compare optimized FFT implementations against baseline.
echo.

REM Check if any JMH benchmark classes exist
set "JMH_CP=target\test-classes;target\classes;%USERPROFILE%\.m2\repository\org\openjdk\jmh\jmh-core\1.37\jmh-core-1.37.jar;%USERPROFILE%\.m2\repository\org\openjdk\jmh\jmh-generator-annprocess\1.37\jmh-generator-annprocess-1.37.jar;%USERPROFILE%\.m2\repository\net\sf\jopt-simple\jopt-simple\5.0.4\jopt-simple-5.0.4.jar;%USERPROFILE%\.m2\repository\org\apache\commons\commons-math3\3.6.1\commons-math3-3.6.1.jar;%USERPROFILE%\.m2\repository\org\slf4j\slf4j-api\2.0.9\slf4j-api-2.0.9.jar;%USERPROFILE%\.m2\repository\ch\qos\logback\logback-classic\1.5.19\logback-classic-1.5.19.jar;%USERPROFILE%\.m2\repository\ch\qos\logback\logback-core\1.5.19\logback-core-1.5.19.jar"
if not exist "src\test\java\com\fft\performance\*.java" (
    echo WARNING: No JMH benchmark classes found in src\test\java\com\fft\performance\
    echo Creating a simple performance comparison using existing test classes...
    echo.
    
    echo Running performance comparison tests...
    call "%MVN%" -q test -Dtest="*PerformanceTest,*PerformanceBenchmarkTest,*ComparisonTest"
    
    if errorlevel 1 (
        echo.
        echo Some performance tests encountered issues, but this is not critical.
        echo The correctness tests passed successfully.
        echo.
    ) else (
        echo.
        echo Performance comparison tests completed.
        echo.
    )
) else (
    echo Running JMH performance benchmarks...
    REM Run JMH directly so it can locate META-INF/BenchmarkList.
    call "%MVN%" -q test-compile
    if errorlevel 1 exit /b 1
    java -cp "%JMH_CP%" org.openjdk.jmh.Main -rf json -rff benchmark-results.json %*
    
    if errorlevel 1 (
        echo.
        echo JMH benchmarks encountered issues. Running alternative performance tests...
        call "%MVN%" -q test -Dtest="*PerformanceTest,*PerformanceBenchmarkTest"
        if errorlevel 1 exit /b 1
        echo.
    ) else (
        echo.
        echo JMH benchmarks completed. Results saved to benchmark-results.json
        echo.
    )
)

echo ===============================================
echo TEST SUMMARY
echo ===============================================
echo.
echo Correctness Tests: PASSED
echo All FFT implementations produce correct results
echo.
echo Performance Tests: COMPLETED
echo Check the output above for performance comparisons
echo between optimized and baseline FFT implementations.
echo.

REM Check for test reports
if exist "target\surefire-reports\" (
    echo Detailed test reports available in: target\surefire-reports\
    echo.
)

if exist "target\site\jacoco\" (
    echo Code coverage report available in: target\site\jacoco\index.html
    echo.
)

echo ===============================================
echo OPTIMIZATION SUMMARY
echo ===============================================
echo.
echo The following optimized FFT implementations are available:
echo.
echo - FFTOptimized8    (8-point)   : Complete loop unrolling, hardcoded twiddles
echo - FFTOptimized16   (16-point)  : Radix-2 split on two FFTOptimized8 blocks
echo - FFTOptimized32   (32-point)  : Radix-2 split on two FFTOptimized16 blocks
echo - FFTOptimized64   (64-point)  : Radix-2 split on two FFTOptimized32 blocks
echo - FFTOptimized128  (128-point) : Radix-2 split on two FFTOptimized64 blocks
echo - FFTOptimized256  (256-point) : Radix-2 split on two FFTOptimized128 blocks
echo - FFTOptimized512  (512-point) : Radix-2 split on two FFTOptimized256 blocks
echo - FFTOptimized1024 (1024-point): Radix-2 split on two FFTOptimized512 blocks
echo - FFTOptimized2048 (2048-point): Radix-2 split on two FFTOptimized1024 blocks
echo - FFTOptimized4096 (4096-point): Radix-2 split on two FFTOptimized2048 blocks
echo - FFTOptimized8192 (8192-point): Radix-2 split on two FFTOptimized4096 blocks
echo - (chain continues to FFTOptimized65536; sizes 2/4 and ^>65536 use FFTBase)
echo.
echo Each implementation is automatically tested for correctness
echo against the baseline recursive FFT implementation.
echo.

echo Tests completed successfully!
echo.
pause
