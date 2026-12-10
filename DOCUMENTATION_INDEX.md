# FFT Library - Documentation Index

**Last Updated**: April 28, 2026 (FFT optimized implementation handoff)
**Current Status**: See `README.md` for the user-facing overview and `docs/performance/` for benchmark reports and optimization handoffs
**Major Reorganization**: Documentation restructured into logical subdirectories

This index organizes all documentation in the FFT library for easy navigation. Documentation is categorized by purpose and audience, with related documents grouped in subdirectories for better discoverability.

---

## 🚀 Getting Started (Start Here!)

| Document | Purpose | Audience |
|----------|---------|----------|
| [README.md](README.md) | Project overview, quick start, features | All users |
| **[USER_GUIDE.md](USER_GUIDE.md)** | **Complete practical guide to using FFTs** | **End users & developers** |
| [CLAUDE.md](CLAUDE.md) | Development guide for Claude Code | AI assistants |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Contributor guidelines and workflow | Contributors |
| **Package JavaDocs** | API-level documentation | Developers |
| └─ [com.fft](src/main/java/com/fft/package-info.java) | Root package overview | All developers |
| └─ [com.fft.core](src/main/java/com/fft/core/package-info.java) | Core FFT interfaces | Core developers |
| └─ [com.fft.factory](src/main/java/com/fft/factory/package-info.java) | Factory pattern docs | Integration developers |
| └─ [com.fft.optimized](src/main/java/com/fft/optimized/package-info.java) | Optimization guide | Performance engineers |
| └─ [com.fft.utils](src/main/java/com/fft/utils/package-info.java) | Utility methods | Application developers |
| └─ [com.fft.demo](src/main/java/com/fft/demo/package-info.java) | Demo applications | Application developers |

---

## 📊 Performance & Optimization

### Current Status
- `FFTOptimized8` and `FFTOptimized16` are the active dedicated size-specific implementations in `src/main/java/com/fft/optimized/`
- other supported power-of-two sizes are handled by `FFTBase`
- `FFT_OPTIMIZATION_HANDOFF_APR2026.md` records the latest low-allocation optimization work and restart context
- historical performance notes remain in `docs/performance/`, but some older documents describe superseded experiments

### Historical Performance Documentation (docs/performance/)

| Document | Content | Date |
|----------|---------|------|
| [FFT_OPTIMIZATION_HANDOFF_APR2026.md](docs/performance/FFT_OPTIMIZATION_HANDOFF_APR2026.md) | **Latest FFT8/FFT16 low-allocation optimization handoff** | Apr 28, 2026 |
| [BASELINE_MEASUREMENT_JAN2026.md](docs/performance/BASELINE_MEASUREMENT_JAN2026.md) | **v2.1 baseline with all optimizations** | Jan 7, 2026 |
| [OPTIMIZATION_COMPLETION_SUMMARY_JAN2026.md](docs/performance/OPTIMIZATION_COMPLETION_SUMMARY_JAN2026.md) | **Final Optimization Summary** | Jan 7, 2026 |
| [PHASE_3_BUTTERFLY_OPTIMIZATION_REPORT.md](docs/performance/PHASE_3_BUTTERFLY_OPTIMIZATION_REPORT.md) | **Butterfly optimization analysis & lessons** | Jan 7, 2026 |
| [PROFILING_RESULTS.md](docs/performance/PROFILING_RESULTS.md) | Profiling data and bottleneck analysis (historical) | Oct 6, 2025 |
| [FASE_2_LESSONS_LEARNED.md](docs/performance/FASE_2_LESSONS_LEARNED.md) | What worked/didn't work in FASE 2 | Oct 6, 2025 |
| [FASE2_FINAL_REPORT.md](docs/performance/FASE2_FINAL_REPORT.md) | FASE 2 comprehensive report | Oct 6, 2025 |
| [CONSENSUS_ANALYSIS.md](docs/performance/CONSENSUS_ANALYSIS.md) | Multi-agent FFT8 variance analysis | Oct 6, 2025 |

**Archived**: [PERFORMANCE_OPTIMIZATION_STATUS.md](docs/archive/fase2/PERFORMANCE_OPTIMIZATION_STATUS_OCT2025.md) (October 2025 status, superseded by v2.1)

---

## 🏗️ Implementation Reports (docs/implementation/)

| Document | Content | Status |
|----------|---------|--------|
| [P0_IMPLEMENTATION_SUMMARY.md](docs/implementation/P0_IMPLEMENTATION_SUMMARY.md) | P0 work (JMH, framework removal) | ✅ Complete |
| [P1_IMPLEMENTATION_SUMMARY.md](docs/implementation/P1_IMPLEMENTATION_SUMMARY.md) | P1 work (profiling, validation) | ✅ Complete |
| [SESSION_RECONSTRUCTION_DEC2026.md](docs/implementation/SESSION_RECONSTRUCTION_DEC2026.md) | Dec 2026 session: fixes bug-001…025, FFT chain 32–65536, JMH results, lessons learned | ✅ Complete |

---

## 🧪 Testing & Validation (docs/testing/)

| Document | Content | Audience |
|----------|---------|----------|
| [JMH_BENCHMARKING_GUIDE.md](docs/testing/JMH_BENCHMARKING_GUIDE.md) | Performance benchmarking guide (consolidated) | Performance engineers |
| [VALIDATION_FRAMEWORK.md](docs/testing/VALIDATION_FRAMEWORK.md) | FFT correctness validation system | QA engineers |
| [PITCH_DETECTION_ANALYSIS.md](docs/testing/PITCH_DETECTION_ANALYSIS.md) | Pitch detection accuracy analysis | Audio engineers |
| [REVIEW_2026-12-10.md](docs/quality/REVIEW_2026-12-10.md) | FFT cache and Windows runner fixes with verification results | Maintainers |

---

## 🏗️ Architecture & Refactoring

| Document | Content | Status |
|----------|---------|--------|
| [REFACTORING_SUMMARY.md](REFACTORING_SUMMARY.md) | Refactoring Phase 1-2 summary | ✅ Current |

---

## 🎵 Audio Processing & Demos (docs/demos/)

| Document | Location | Description |
|----------|----------|-------------|
| [DEMO_DOCUMENTATION.md](docs/demos/DEMO_DOCUMENTATION.md) | Comprehensive demo guide | Audio feature documentation |
| [HOWTO_SONG_RECOGNITION.md](docs/demos/HOWTO_SONG_RECOGNITION.md) | Song recognition how-to | End users |
| [SONG_DATABASE_GUIDE.md](docs/demos/SONG_DATABASE_GUIDE.md) | Song database guide | End users |
| [SONG_RECOGNITION_LESSONS.md](docs/demos/SONG_RECOGNITION_LESSONS.md) | Lessons learned | Developers |
| [DEMO_TESTING_SUMMARY.md](docs/demos/DEMO_TESTING_SUMMARY.md) | Demo test coverage | QA reference |
| [FFT_Library.md](docs/demos/FFT_Library.md) | Legacy library documentation | Historical |

---

## 📋 Archived Documentation (docs/archive/)

**25 documents archived** to eliminate duplication and preserve history.

### Archive Location
See [docs/archive/README.md](docs/archive/README.md) for complete archive index.

### Archived Categories

#### Completed Planning Documents (4 files) → docs/archive/completed/
- DOCUMENTATION_DEDUPLICATION_PLAN.md, OPTIMIZATION_ROADMAP_PHASE_2.md
- REORGANIZATION_PLAN.md, ROADMAP_DESIGN_DEC2025.md

#### Historical Documents (15 files) → docs/archive/historical/
- CLEANUP_PLAN.md, CLEANUP_SUMMARY.md, FIXES_APPLIED.md
- CRITICAL_ISSUES.md, CORRECTED_ANALYSIS.md, OPTIMIZATION_ACTIONS.md
- CURRENT_STATUS_SUMMARY.md, PERFORMANCE_IMPROVEMENT_PLAN.md
- REFACTORING_ROADMAP.md, TEST_COVERAGE_SUMMARY.md
- SESSION_RESUME_JAN2026.md, QWEN_LEGACY_TOOL_CONTEXT.md
- FLAKY_TEST_FIXES.md, TESTING_COMPLIANCE_JUN2025.md, AGENTS.md

#### FASE 2 Archive (6 files) → docs/archive/fase2/
- OPTIMIZATION_LESSONS_LEARNED.md, FASE2_OVERHEAD_REMOVAL.md
- OPTIMIZATION_2_ANALYSIS.md, OPTIMIZATION_REPORT_JAN2026.md
- PERFORMANCE_MEASUREMENT_CRISIS.md, PERFORMANCE_OPTIMIZATION_STATUS_OCT2025.md

---

## 🎯 Quick Reference by Role

### For New Users
1. **Start with [USER_GUIDE.md](USER_GUIDE.md) for step-by-step instructions** ⭐
2. Read [README.md](README.md) for project overview
3. See [package-info.java](src/main/java/com/fft/package-info.java) for API structure
4. Review [demo package docs](src/main/java/com/fft/demo/package-info.java) for examples
5. Check [DEMO_DOCUMENTATION.md](docs/demos/DEMO_DOCUMENTATION.md) for audio processing

### For Developers
1. **[USER_GUIDE.md](USER_GUIDE.md) - How to use the library in your code** ⭐
2. [CLAUDE.md](CLAUDE.md) - Development commands and workflows
3. [CONTRIBUTING.md](CONTRIBUTING.md) - Contributor guidelines
4. [package-info.java files](src/main/java/com/fft/) - Package-level API docs
5. [VALIDATION_FRAMEWORK.md](docs/testing/VALIDATION_FRAMEWORK.md) - Testing approach
6. [REFACTORING_SUMMARY.md](REFACTORING_SUMMARY.md) - Architecture overview

### For Performance Engineers
1. [FFT_OPTIMIZATION_HANDOFF_APR2026.md](docs/performance/FFT_OPTIMIZATION_HANDOFF_APR2026.md) - **Latest FFT8/FFT16 optimization handoff**
2. [OPTIMIZATION_COMPLETION_SUMMARY_JAN2026.md](docs/performance/OPTIMIZATION_COMPLETION_SUMMARY_JAN2026.md) - Historical v2.1 state
3. [PROFILING_RESULTS.md](docs/performance/PROFILING_RESULTS.md) - Profiling data
4. [FASE_2_LESSONS_LEARNED.md](docs/performance/FASE_2_LESSONS_LEARNED.md) - What worked
5. [optimized package docs](src/main/java/com/fft/optimized/package-info.java) - Optimization techniques
6. [JMH_BENCHMARKING_GUIDE.md](docs/testing/JMH_BENCHMARKING_GUIDE.md) - Benchmarking howto

### For Quality Assurance
1. [VALIDATION_FRAMEWORK.md](docs/testing/VALIDATION_FRAMEWORK.md) - Validation approach
2. [DEMO_TESTING_SUMMARY.md](docs/demos/DEMO_TESTING_SUMMARY.md) - Demo test coverage
3. [JMH_BENCHMARKING_GUIDE.md](docs/testing/JMH_BENCHMARKING_GUIDE.md) - Performance testing
4. [PITCH_DETECTION_ANALYSIS.md](docs/testing/PITCH_DETECTION_ANALYSIS.md) - Accuracy analysis

### For AI Assistants (Claude Code)
1. [CLAUDE.md](CLAUDE.md) - **Primary reference**
2. [OPTIMIZATION_COMPLETION_SUMMARY_JAN2026.md](docs/performance/OPTIMIZATION_COMPLETION_SUMMARY_JAN2026.md) - Optimization state
3. [DOCUMENTATION_INDEX.md](DOCUMENTATION_INDEX.md) - This file
4. [docs/archive/README.md](docs/archive/README.md) - Historical documentation

---

## 📦 Documentation Statistics

**Current State** (April 28, 2026):
- **Root Directory**: 6 .md files
- **docs/performance/**: 8 files
- **docs/implementation/**: 3 files
- **docs/testing/**: 3 files
- **docs/demos/**: 6 files
- **docs/quality/**: 2 files
- **docs/archive/**: 25 files (4 completed + 15 historical + 6 fase2)

**Breakdown by Location**:
- **Root**: 6 (README, USER_GUIDE, CLAUDE, CONTRIBUTING, INDEX, REFACTORING_SUMMARY)
- **docs/performance/**: 8 (APR2026_HANDOFF, BASELINE, CONSENSUS, FASE2_LESSONS, FASE2_REPORT, OPTIMIZATION_SUMMARY, PHASE3_BUTTERFLY, PROFILING)
- **docs/implementation/**: 3 (P0_SUMMARY, P1_SUMMARY, SESSION_RECONSTRUCTION_DEC2026)
- **docs/testing/**: 3 (JMH_GUIDE, VALIDATION, PITCH_ANALYSIS)
- **docs/demos/**: 6 (DEMO_DOCS, HOWTO_SONG, SONG_DB_GUIDE, SONG_LESSONS, DEMO_TESTING, FFT_LIBRARY)
- **docs/archive/**: 25 files organized in completed/, historical/, fase2/

---

## 🔄 Recent Changes

### April 28, 2026 - FFT8/FFT16 Low-Allocation Optimization Handoff
**Added**: Latest performance handoff in docs/performance/FFT_OPTIMIZATION_HANDOFF_APR2026.md
- Documents changes to `FFTResult`, `FFTOptimized8`, `FFTOptimized16`, and JMH benchmarks
- Records short-run JMH results and allocation measurements
- Includes validation commands and restart guidance
- Notes remaining caveats and next recommended benchmark steps

### November 4, 2025 - User Guide Added
**Added**: Comprehensive USER_GUIDE.md (1000+ lines)
- Complete step-by-step instructions for using the FFT library
- 13 sections covering installation through troubleshooting
- 4 complete working examples (frequency analyzer, spectrum analyzer, audio file analyzer, guitar tuner)
- Practical, clear, and unambiguous guide for end users
- Covers basic usage, audio processing, performance optimization, error handling

### November 4, 2025 - Major Reorganization
**Goals**: Improve discoverability, reduce clutter, consolidate duplicates

**Changes Made**:
1. ✅ **Consolidated JMH Documentation**
   - Merged JMH_RUNNER_README.md into JMH_BENCHMARKING_GUIDE.md
   - Single comprehensive guide for JMH usage
   - Location: docs/testing/JMH_BENCHMARKING_GUIDE.md

2. ✅ **Created Logical Subdirectories**
   - docs/performance/ - Performance analysis and profiling
   - docs/implementation/ - Implementation reports (P0, P1)
   - docs/testing/ - Testing, validation, benchmarking
   - docs/demos/ - Demo documentation
   - docs/archive/completed/ - Completed planning documents

3. ✅ **Moved 16 Documents to New Locations**
   - 5 performance docs → docs/performance/
   - 2 implementation reports → docs/implementation/
   - 4 testing docs → docs/testing/
   - 3 demo docs → docs/demos/
   - 1 completed plan → docs/archive/completed/
   - Removed 2 old JMH files (consolidated)

4. ✅ **Cleaner Root Directory**
   - Reduced from 19 to 7 markdown files
   - Only essential user-facing docs in root
   - Better professional appearance

**Benefits**:
- Easier navigation for specific roles
- Reduced cognitive load for new contributors
- Single source of truth for JMH documentation
- Logical grouping of related documents
- All changes tracked in git history

### October 6, 2025 - First Cleanup
- Archived 12 obsolete/duplicate documents
- Eliminated 2,344 lines of duplicate content
- Established single source of truth for each topic

---

## 📖 Documentation Standards

### File Placement Guidelines

**Root Directory**:
- User guides (README, CONTRIBUTING)
- Development guides (CLAUDE)
- Master index (DOCUMENTATION_INDEX)
- Current status docs (PERFORMANCE_OPTIMIZATION_STATUS)
- Architecture overviews (REFACTORING_SUMMARY)

**docs/performance/**:
- Profiling reports
- Benchmark results
- Performance analysis
- Optimization lessons

**docs/implementation/**:
- Implementation summaries (P0, P1, etc.)
- Feature implementation reports
- Migration guides

**docs/testing/**:
- Testing frameworks
- Validation approaches
- Benchmarking guides
- Accuracy analysis

**docs/demos/**:
- Demo documentation
- Demo testing summaries
- Usage examples

**docs/archive/**:
- Completed work
- Historical documents
- Superseded documentation

### Naming Conventions

- Use UPPERCASE for important docs (README, CONTRIBUTING, CLAUDE)
- Use descriptive names (VALIDATION_FRAMEWORK not VALIDATION)
- Include version/phase in reports (P0_IMPLEMENTATION_SUMMARY)
- Use consistent prefixes (FASE2_, JMH_, etc.)

### For New Documentation

- Place in appropriate category above
- Update this index
- Follow existing format conventions
- Include date and author
- Mark status clearly (✅ Complete, ⚠️ WIP, ❌ Outdated)

### For JavaDoc

- All public classes must have class-level JavaDoc
- All public methods must document parameters and returns
- Include @since tags for version tracking
- Add usage examples for complex APIs
- Link to related classes with @see tags

### For Markdown

- Use clear heading hierarchy
- Include table of contents for docs >100 lines
- Add code examples in language-specific blocks
- Date all documents
- Update cross-references when moving files

---

## 🔗 Cross-Reference Update Policy

When moving or renaming documentation:
1. Update all internal links in moved documents
2. Update references in CLAUDE.md
3. Update this index
4. Update package-info.java if applicable
5. Test all links before committing

---

**Need Help?** See [CLAUDE.md](CLAUDE.md) for development guidance or [README.md](README.md) for user documentation.
