# Documentation Update Report

**Date/Time**: 2026-09-08 20:30 IST
**Project**: OnionAI
**Task**: Apply architecture review corrections to documentation (documentation-only)

---

## Files Modified

| File | Status | Lines Changed |
|------|--------|---------------|
| `docs/PRD.md` | Modified | ~2 lines |
| `docs/Architecture.md` | Modified | ~120 lines (7 sections) |
| `docs/Rules.md` | Modified | ~45 lines (3 sections + 3 new sections) |
| `docs/Phases.md` | Modified | ~180 lines (Phases 1, 4, 5→5a/5b, 5.5, 6, 7, 8, 10, 11, graph) |
| `docs/Design.md` | Modified | ~55 lines (5 sections) |
| `docs/reports/DOCUMENTATION_UPDATE_REPORT.md` | **Created** | New file |

---

## Section-by-Section Changes

### PRD.md
| Section | Change |
|---------|--------|
| §4.1 (Included) → "Image validation" row | "Blur, exposure, occlusion, reference object detection" → "Validated image quality checks (blur, exposure, occlusion, reference object)" |

### Architecture.md
| Section | Change |
|---------|--------|
| §1 Technology Stack | Room moved from Phase 1 → Phase 4; Added Kotlin Serialization row (Phase 8) |
| §3 Module Structure | Removed `core/common/` and `core/design/`; Updated current state note to reflect single-module Phase 1–3 |
| §4.1 AI Output → Policy Input | **Complete replacement**: Defined minimal `ModelOutput` (raw AI output) and `QualityAttributes` (post-processed); Removed detailed `OnionMeasurement`, `DefectMeasurement`, `CalibrationResult`, `ImageQualityMetrics`, `UncertaintyFlag` from this doc; Added note that detailed models defined in implementation phases |
| §4.2 Policy Configuration | Simplified JSON to MVP-only (policyVersion, standardName, sizeGrades, defectTolerances); Removed mandatoryConditions, uncertaintyThresholds, reportFields, effectiveDate; Added note about Phase 8 schema definition |
| §4.3 Rules Engine Interface | Added note: "`PolicyConfig` deserialization and schema migration strategy defined in Phase 8" |
| §6 Calibration Flow | Added explicit no-calibration branch with `CALIBRATION_MISSING` flag |
| §8 Report Generation | QR description updated: format TBD in Phase 10; encoding/hash/key management deferred |
| §9 AI Model Interface Abstraction | `analyze()` returns `ModelOutput`; Added `getInputSpec()`; Removed `calibration` parameter |
| §14 Three-Person Ownership | Added interface ownership table with phase annotations |

### Rules.md
| Section | Change |
|---------|--------|
| §8 Three-Person Ownership | Updated module paths with phase annotations; Removed `core/common`, `core/design` references |
| §15 Result Design Rules | Added authoritative `UncertaintyFlag` enum list matching Architecture.md §4.1 |
| **§19 No Useless Code (NEW)** | Permanent principle: "NO USELESS CODE. Every implementation must have a current requirement..." |
| **§20 Algorithm Selection Principle (NEW)** | "When multiple suitable algorithms exist, select the best appropriate option based on correctness, measurable performance, memory usage, reliability, compatibility, maintainability and evidence. Do not keep an inferior approach merely because it is easier to code." |
| **§21 Architecture Complexity Principle (NEW)** | "Do not make architecture more complex unless the requirement justifies it. Prefer the smallest architecture that supports current requirements and clearly foreseeable changes." |

### Phases.md
| Phase | Changes |
|-------|---------|
| **Phase 0** | No changes |
| **Phase 1** | **Complete rewrite**: Single `app` module; package-based structure; no multi-module; no Room, Serialization, Hilt, CameraX, AI; only Navigation + ViewModel dependencies |
| **Phase 2** | No changes |
| **Phase 3** | No changes |
| **Phase 4** | Renamed "Image Pipeline & Persistence"; Added Room setup deliverables; Added Room dependencies; Added guard rails |
| **Phase 5** | **Split into 5a (AI Training) and 5b (Mobile AI Integration)** with explicit Model Handoff Package artifact |
| **Phase 5.5** | Updated to depend on both 5a and 5b; Updated guard rails |
| **Phase 6** | Added dependency on Phase 5b |
| **Phase 7** | Added dependencies on Phase 5b + Phase 4 |
| **Phase 8** | Added Serialization dependency; Changed to MVP standard only; Added guard rail about schema extensibility |
| **Phase 10** | Removed specific PDF/QR library names → "Evaluate options" |
| **Phase 11** | Removed "dynamic features if needed" |
| **Dependency Graph** | Updated mermaid to show 5a/5b split |

### Design.md
| Section | Change |
|---------|--------|
| §3.3 Scan Screen | Added "No Calibration" state; Updated guidance overlay text |
| §3.5 Result Screen | Added note about `CALIBRATION_MISSING` display ("~68 mm (uncalibrated)" with amber warning) |
| §5 Uncertainty Flags | **Complete replacement** to match Architecture.md §4.1 exactly; Added "Authoritative source" note |
| §7 Error & Empty States | Added "No calibration" row with "Retry" / "Continue" actions |
| §11 Design Tokens | Removed `mobile/core/design/` reference; Added inline definition + extraction note |
| §12 What Design Avoids | Added "Premature design token modules (`core/design`)" |

---

## Decisions Applied (23 from Architecture Review + Plan)

| # | Decision | Applied In |
|---|----------|------------|
| 1 | Single Android app module through early phases | Phases.md Phase 1, Architecture.md §3 |
| 2 | Room moved to Phase 4 | Architecture.md §1, Phases.md Phase 4 |
| 3 | No Hilt; manual constructor injection | Phases.md Phase 1, Architecture.md §1 |
| 4 | Kotlin Serialization to Phase 8 | Architecture.md §1, Phases.md Phase 8 |
| 5 | Minimal AI interface (`ModelOutput`); post-processing separated | Architecture.md §4.1, §9 |
| 6 | No speculative domain models frozen | Architecture.md §4.1 note |
| 7 | Phase 5 split into 5a/5b with handoff | Phases.md Phase 5a, 5b, 5.5 |
| 8 | No committed image-quality algorithms | Phases.md Phase 4, Architecture.md §4.1 |
| 9 | Explicit no-calibration user flow | Architecture.md §6, Design.md §3.3, 3.5, 7 |
| 10 | Removed `core/common`, `core/design` | Architecture.md §3, Rules.md §8, Design.md §11, 12 |
| 11 | Single source of truth for uncertainty flags | Architecture.md §4.1, Rules.md §15, Design.md §5 |
| 12 | QR cryptographic format deferred | Architecture.md §8, Design.md §3.6 |
| 13 | PolicyConfig serialization deferred to Phase 8 | Architecture.md §4.2, §4.3, Phases.md Phase 8 |
| 14 | PDF library selection deferred | Phases.md Phase 10 |
| 15 | Central pipeline preserved | All files |
| 16 | Government customization requirement preserved | All files |
| 17 | Fact/target/planned/future/measured distinction preserved | PRD.md, Architecture.md, Phases.md |
| 18 | No invented data/benchmarks | PRD.md, Architecture.md, Phases.md |
| 19 | NO USELESS CODE principle | Rules.md §19 |
| 20 | Algorithm selection principle | Rules.md §20 |
| 21 | Architecture complexity principle | Rules.md §21 |
| 22 | Simple UX despite modular architecture | Design.md, PRD.md |
| 23 | Future extensibility at clean interfaces only | Architecture.md, Phases.md |

---

## Decisions Intentionally Deferred (10)

| # | Decision | Deferred To |
|---|----------|-------------|
| 1 | `CalibrationResult` data model | Phase 4/7 implementation |
| 2 | `ImageQualityMetrics` data model | Phase 4 implementation |
| 3 | Full `PolicyConfig` + serialization annotations | Phase 8 implementation |
| 4 | Policy schema migration strategy | Phase 8 (when 2nd standard added) |
| 5 | QR payload exact format (JSON/CBOR), HMAC algorithm, key management | Phase 10 |
| 6 | PDF generation library selection | Phase 10 |
| 7 | Multi-module Gradle structure | Phase 4+ evaluation |
| 8 | DI framework (Hilt vs manual) | When dependency graph complexity justifies |
| 9 | Specific image validation algorithms | Phase 4 experiments |
| 10 | Design token shared module | When 3+ features share tokens |

---

## Dependencies Added/Removed

| Category | Result |
|----------|--------|
| Dependencies added to documentation | **NONE** (only moved between phases) |
| Dependencies removed from documentation | **NONE** |
| Android source code changes | **NONE** |
| Gradle/build file changes | **NONE** |

---

## Directories Created

| Directory | Purpose |
|-----------|---------|
| `docs/reports/` | For documentation audit reports |

---

## Source Code Changes

**NONE** — This was a documentation-only task as specified.

---

## Memory.md Status

**NOT CREATED** — Per spec §15: "Do NOT create Memory.md during initial documentation. Create it when coding begins."

---

## Unresolved Issues

None — all review decisions have been applied or explicitly deferred with clear ownership and phase targets.

---

## Cross-File Verification Results

| Check | Files | Status |
|-------|-------|--------|
| UncertaintyFlag enum identical | Architecture.md §4.1, Design.md §5, Rules.md §15 | ✅ **PASS** — Single source in Architecture.md |
| Phase 1 minimal (no Room, Serialization, Hilt, CameraX, AI) | Phases.md Phase 1, Architecture.md §1 | ✅ **PASS** |
| Room in Phase 4 | Architecture.md §1, Phases.md Phase 4 | ✅ **PASS** |
| Serialization in Phase 8 | Architecture.md §1, Phases.md Phase 8 | ✅ **PASS** |
| Phase 5 split into 5a/5b with handoff | Phases.md | ✅ **PASS** |
| No specific PDF/QR libraries in Phase 10 | Phases.md Phase 10 | ✅ **PASS** |
| No "dynamic features" in Phase 11 | Phases.md Phase 11 | ✅ **PASS** |
| Calibration no-calibration path | Architecture.md §6, Design.md §3.3/3.5/7 | ✅ **PASS** |
| AI interface returns `ModelOutput` only | Architecture.md §4.1, §9 | ✅ **PASS** |
| Policy JSON MVP-minimal | Architecture.md §4.2, Phases.md Phase 8 | ✅ **PASS** |
| Central pipeline preserved | All files | ✅ **PASS** |
| Offline-first, no backend preserved | All files | ✅ **PASS** |
| Honest-data claims preserved | All files | ✅ **PASS** |
| Government customization mandate preserved | All files | ✅ **PASS** |
| Module structure consistent | Architecture.md §3, Rules.md §8, Phases.md Phase 1 | ✅ **PASS** |

---

## Summary

All 23 decisions from the architecture review have been applied to the 5 documentation files. The documentation now:

1. **Reflects minimal Phase 1 scope** — single module, no premature dependencies
2. **Separates AI inference from post-processing** — stable `ModelOutput` contract
3. **Defers speculative models** — `CalibrationResult`, `ImageQualityMetrics`, full `PolicyConfig` defined in implementation phases
4. **Splits AI/Android work** — clear Phase 5a/5b with handoff artifact
5. **Removes speculative modules** — no `core/common`, `core/design`
6. **Aligns uncertainty terminology** — single source of truth
7. **Deferred crypto/QR/PDF specifics** — to Phase 10
8. **Adds permanent engineering principles** — No Useless Code, Algorithm Selection, Architecture Complexity

**Phase 1 is ready to start** with the corrected minimal scope.

**Report file**: `docs/reports/DOCUMENTATION_UPDATE_REPORT.md`