# FFT validation evidence, December 10, 2026

This directory preserves the benchmark and validation files generated while working on Git revision `945853cc598f44144d2dbee66a07760a338fdf6f` and during the subsequent documentation review. The documentation edits were local. The [validation report](../../FFT_VALIDATION_AND_BENCHMARKS_DEC2026.md) records the method, environment and per-size results.

## Find the data

| Need | File |
|---|---|
| All 131 JMH cases and their raw iteration measurements | [Full JMH results](jmh-suite-all-methods.json) |
| The four supplemental FFTBase timings with input clones | [Fallback JMH results](jmh-fftbase-fallback-with-input-clones.json) |
| Two-fork timings for sizes 8 and 16 | [Small-size JMH repeat](jmh-repeat-dedicated-8-16.json) |
| Two-fork timings for sizes 8192, 32768 and 65536 | [Large-size JMH repeat](jmh-repeat-dedicated-8192-32768-65536.json) |
| Maximum numerical errors for each size and implementation | [Numerical audit CSV](fft-numerical-audit-by-size.csv) |
| Re-run the independent Commons Math and direct DFT comparisons | [Audit source](FFTAudit.java) |
| Maven test counts and timing for each suite | [Test suite CSV](maven-verification-test-suites.csv) |
| Integration test summary and coverage counters | [Failsafe summary](maven-failsafe-integration-summary.xml), [JaCoCo report](jacoco-library-coverage.xml) |
| URLs seen in the reviewed documentation and Git origin | [URL catalogue](documentation-source-urls.tsv) |
| Original file paths, stored sizes and checksums | [Artifact inventory](ARTIFACT_INVENTORY.csv), [SHA-256 manifest](SHA256SUMS) |

The JMH console logs preserve the original output. The Maven and Javadoc logs omit console lines containing local checkout or user paths. There are separate logs for the complete JMH run, supplemental cases, repeated measurements, both Maven verification runs and Javadoc generation. The coverage XML and per-suite test CSV are from the documentation verification run. The JaCoCo report covers library code and excludes the demo package. The audit CSV contains the 32 size-and-implementation rows. The preamble from the original audit listed the advertised powers of two from 2 through 65536.

The benchmark JSON retains JMH's original units and measurements. The published table converts nanoseconds to microseconds and uses the repeated runs where indicated. Run the independent audit from the repository root with Java 17 and the PowerShell classpath from the [JMH guide](../../../testing/JMH_BENCHMARKING_GUIDE.md). The audit uses Apache Commons Math 3.6.1.

```powershell
java -cp $fftClasspath docs/performance/data/2026-12-10-fft-validation/FFTAudit.java
```

The [documentation link checker](check-documentation-links.py) can be run with Python from the repository root. The [documentation index](../../../../DOCUMENTATION_INDEX.md) locates the maintained guides and historical records in their original paths.

## Check integrity and find duplicates

Run the following PowerShell block from this directory. The manifest uses SHA-256 on the stored bytes. Equal hashes identify byte-identical copies. Different encodings, line endings or compression can yield different hashes for equivalent content. This archive preserves checked-in bytes across Git line-ending settings.

```powershell
$fftEvidence = Get-Content -LiteralPath 'SHA256SUMS' | ForEach-Object {
    $expectedHash, $archiveFile = $_ -split '  ', 2
    $actualHash = (Get-FileHash -LiteralPath $archiveFile -Algorithm SHA256 -ErrorAction Stop).Hash
    if ($actualHash -ne $expectedHash) { throw "SHA-256 mismatch for $archiveFile" }
    [pscustomobject]@{ File = $archiveFile; SHA256 = $actualHash }
}
$fftDuplicates = $fftEvidence | Group-Object SHA256 | Where-Object Count -gt 1
if ($fftDuplicates) { throw "Duplicate content in the inventory" }
"Verified $($fftEvidence.Count) files"
```

On systems with GNU Coreutils, use `sha256sum -c SHA256SUMS`. When adding artifacts, check the hash before copying and record a new dated entry for new content. The inventory and manifest are generated metadata. The manifest excludes itself.
