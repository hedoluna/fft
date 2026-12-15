@echo off
setlocal
REM JMH Benchmark Runner for FFT Library
REM
REM This script runs JMH benchmarks using direct java -cp instead of exec-maven-plugin
REM which has issues finding the META-INF/BenchmarkList resource in test-classes.
REM
REM Usage:
REM   run-jmh-benchmarks.bat                    # Run all benchmarks
REM   run-jmh-benchmarks.bat FFTBaseProfiling  # Run specific benchmark

REM Maven: use MVN from the environment if set, else the project's local install,
REM else mvn on PATH.
if not defined MVN (
  if exist "C:\dev\tools\apache-maven-3.9.16\bin\mvn.cmd" (
    set "MVN=C:\dev\tools\apache-maven-3.9.16\bin\mvn.cmd"
  ) else (
    for %%I in (mvn.cmd) do set "MVN=%%~$PATH:I"
  )
)
if not defined MVN (
  echo ERROR: Maven was not found. Set MVN or add mvn.cmd to your PATH.
  exit /b 1
)

REM Compile test classes and generate JMH metadata
echo Compiling test classes and generating JMH metadata...
call "%MVN%" clean test-compile
if errorlevel 1 exit /b %errorlevel%

REM Build classpath
set CP=target\test-classes;target\classes
set CP=%CP%;%USERPROFILE%\.m2\repository\org\openjdk\jmh\jmh-core\1.37\jmh-core-1.37.jar
set CP=%CP%;%USERPROFILE%\.m2\repository\org\openjdk\jmh\jmh-generator-annprocess\1.37\jmh-generator-annprocess-1.37.jar
set CP=%CP%;%USERPROFILE%\.m2\repository\net\sf\jopt-simple\jopt-simple\5.0.4\jopt-simple-5.0.4.jar
set CP=%CP%;%USERPROFILE%\.m2\repository\org\apache\commons\commons-math3\3.6.1\commons-math3-3.6.1.jar
set CP=%CP%;%USERPROFILE%\.m2\repository\org\slf4j\slf4j-api\2.0.9\slf4j-api-2.0.9.jar
set CP=%CP%;%USERPROFILE%\.m2\repository\ch\qos\logback\logback-classic\1.5.19\logback-classic-1.5.19.jar
set CP=%CP%;%USERPROFILE%\.m2\repository\ch\qos\logback\logback-core\1.5.19\logback-core-1.5.19.jar

REM Forward the full argument list, including any optional benchmark pattern.
java -cp "%CP%" org.openjdk.jmh.Main %*
exit /b %errorlevel%
