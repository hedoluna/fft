# FFT-256 comparison evidence, 20 December 2026

This directory records the JMH comparison described in the [FFT-256 experiment](../../FFT256_EXPERIMENT_2026-12-20.md#extended-comparison). It contains 16 JSON results and 16 console logs: two baseline and two candidate runs for each combination of real or complex input and one or four threads. The name `real-1-base1`, for example, identifies real input, one thread and the first baseline run.

Find this collection and other performance evidence in the [catalog](../CATALOG.md).

The baseline source is from commit `38da935`; the candidate source SHA-256 and measurement configuration are recorded in the report. JSON includes JMH iteration data and GC allocation metrics. Logs record the JMH and JVM configuration. These measurements do not establish performance on other machines or JVMs.

`run-comparison.ps1` rebuilds the baseline class from Git and gives it classpath precedence. First compile the candidate and benchmark metadata with `mvn test-compile`, use JDK 17 with `java` and `javac` on PATH, and populate the default Maven local repository. By default the script overwrites files with matching names in this directory; pass `-OutputDirectory` to keep a new run separate:

```powershell
mvn test-compile
.\docs\performance\data\2026-12-20-fft256\run-comparison.ps1 -OutputDirectory "$env:TEMP\fft256-new-run"
```

`SHA256SUMS.txt` records the hashes of the archived JSON, logs and script as collected. Git preserves those files byte-for-byte through `.gitattributes`. On Windows, compare individual entries with `Get-FileHash -Algorithm SHA256 <path>`. The candidate source hash in the report identifies the bytes measured on the original machine; line-ending conversion may change its hash in another checkout.
