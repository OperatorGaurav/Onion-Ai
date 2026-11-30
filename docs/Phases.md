# OnionAI — Development Phases

## Overview

Phased incremental development per spec §16. **Do not implement future phases early.** Each phase has clear deliverables and explicit guard rails.

---

## Phase 0 — Documentation & Repository Foundation (CURRENT)

**Goal**: Establish documentation baseline and repository structure.

### Deliverables
- [x] `docs/PRD.md` — Product requirements
- [x] `docs/Architecture.md` — Technical architecture, stack, interfaces
- [x] `docs/Rules.md` — Agent, coding, dependency, performance, AI boundaries
- [x] `docs/Phases.md` — This document
- [x] `docs/Design.md` — UI/UX design
- [ ] `docs/Memory.md` — **NOT created yet** (created when coding begins per spec §15)

### Guard Rails
- No Android code changes
- No dependencies added
- No modules created
- No speculative code

---

## Phase 1 — Android Foundation

**Goal**: Working Compose app with navigation, theme, and Home screen.

### Deliverables
- Single `app` module (no multi-module)
- Package structure: `feature.home`, `feature.scan`, `feature.result`, `feature.history`, `core.camera` (stub interface), `core.ml` (interface only)
- Compose Navigation — Home, Scan (placeholder), Result (placeholder), History
- Material 3 theme with OnionAI branding
- Home screen: "New Inspection" → New Inspection screen → Scan placeholder
- Manual constructor injection only (no DI framework)
- Unit test structure (JUnit + Compose testing)

### NOT in This Phase
- CameraX
- Room database
- AI inference
- Real inspection flow
- Report generation
- Multi-module Gradle structure
- Kotlin Serialization
- Hilt/DI framework

### Dependencies to Add (with justification)
| Dependency | Reason |
|------------|--------|
| `androidx.navigation:navigation-compose` | Screen navigation |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | ViewModels |

---

## Phase 2 — Simple Inspection UI

**Goal**: End-to-end UI flow with dummy data.

### Deliverables
- New Inspection screen (lot info, variety, location — offline)
- Scan screen placeholder (camera preview area, capture button disabled)
- Analyzing screen (progress indicator)
- Result screen with dummy observations/decision/explanation
- History screen with list + detail navigation
- ViewModels for each screen
- Dummy data repository (in-memory, replaced by Room in Phase 4)

### Guard Rails
- No real camera
- No real AI
- No real measurements
- No report generation

---

## Phase 3 — CameraX Integration

**Goal**: Working camera capture with flash, orientation, error handling.

### Deliverables
- Camera permissions (runtime request)
- PreviewView with Preview use case
- ImageCapture use case (JPEG, max resolution)
- Flash modes: OFF, ON, AUTO, TORCH
- Orientation handling (EXIF rotation)
- Error handling: permission denied, camera unavailable, capture failure
- Captured image passed to inspection flow

### Dependencies to Add
| Dependency | Reason |
|------------|--------|
| `androidx.camera:camera-core` | Core CameraX |
| `androidx.camera:camera-camera2` | Camera2 backend |
| `androidx.camera:camera-lifecycle` | Lifecycle integration |
| `androidx.camera:camera-view` | PreviewView |

### Guard Rails
- No image analysis use case yet (Phase 4)
- No ML inference
- No validation pipeline

---

## Phase 4 — Image Pipeline & Persistence

**Goal**: Validated, preprocessed images ready for AI; local persistence operational.

### Deliverables
- Image validation:
  - Blur detection (algorithm selected by experiment)
  - Exposure check (algorithm selected by experiment)
  - Occlusion / reference object detection
  - Minimum resolution check
- Preprocessing:
  - Resize to model input size (letterbox/pad)
  - Normalize (ImageNet or model-specific)
  - EXIF orientation correction
- Memory efficiency:
  - Bitmap pooling / inBitmap
  - Coroutine-based background processing
  - No OOM on repeated captures
- Calibration reference detection (known-size object)
- Room database setup: entities (Inspection, Sample, Defect, PolicyConfig, CalibrationRecord), DAOs, repositories
- In-memory dummy repository replaced by Room

### Dependencies to Add
| Dependency | Reason |
|------------|--------|
| `androidx.room:room-runtime` | Local DB |
| `androidx.room:room-compiler` | Compile-time query checks |
| `androidx.room:room-ktx` | Kotlin extensions |

### Guard Rails
- No AI inference
- No measurements
- Validation thresholds configurable (not hardcoded)

---

## Phase 5a — AI Baseline (Person 2 — AI Track)

**Goal**: Trained, evaluated, exported instance segmentation model.

### Deliverables (AI side — `ai/` directory)
- Dataset collection: public/licensed datasets + controlled smartphone captures
- Annotation: CVAT setup, class taxonomy (onion, sprout, rot, mechanical_damage, skin_defect), annotation rules, QA sampling
- Training: Lightweight segmentation model (YOLO-seg, RT-DETR, or justified alternative)
- Evaluation: Precision, recall, F1, mAP, segmentation metrics on held-out test set
- Failure analysis: Shadows, soil, reflections, low light, overlap, unusual shape, subtle damage, small sprouts, ambiguous rot
- Human baseline: Multiple grader comparison where possible
- Export: ONNX / TFLite with quantization, operator compatibility check
- **Model Handoff Package**: Exported model (.onnx/.tflite) + `ModelMetadata` (input size, classes, normalization params, quantization info) + benchmark report (latency, RAM, accuracy on held-out set)

### Guard Rails
- **No model locked without measured metrics** (spec §5)
- **No benchmark numbers invented**
- **No government policy in model**
- Mobile inference runtime selected by ACTUAL benchmarking on target devices

---

## Phase 5b — Mobile AI Integration (Person 1 — Android Track)

**Goal**: Integrate exported model into app via `InferenceEngine`.

### Deliverables (Android side)
- `mobile/core/ml` package with `InferenceEngine` interface
- Runtime integration (ONNX Runtime or LiteRT — selected by benchmark)
- Model bundled in assets (offline-first)
- `ModelOutput` → `QualityAttributes` post-processing pipeline (in `mobile/core/image`)
- Warmup, benchmarking on target devices

### Guard Rails
- **No model locked without measured metrics** (spec §5)
- **No benchmark numbers invented**
- **No government policy in model**
- Mobile inference runtime selected by ACTUAL benchmarking on target devices

---

## Phase 5.5 — Real-World Validation

**Goal**: Honest assessment on held-out and challenge data.

### Deliverables
- Held-out test set (source-disjoint or location-disjoint where possible)
- Challenge cases: shadows, soil, reflections, low light, overlap, unusual shape, subtle damage, small sprouts, ambiguous rot
- Failure analysis report with examples
- Human-AI agreement metrics (multiple graders)
- Uncertainty calibration: confidence scores match actual accuracy
- Decision: proceed to Phase 6 or iterate Phase 5a/5b

### Guard Rails
- **No "AI must beat humans" claims** (spec §9)
- No deployment without this phase

### Dependencies
- Requires **both Phase 5a and Phase 5b** complete

---

## Phase 6 — Visible Defect Intelligence

**Goal**: Robust defect detection and measurement.

### Deliverables
- Improved defect segmentation (sprouts, rot, mechanical damage, skin defects)
- Defect classification confidence calibration
- Defect area measurement (pixel → mm² via calibration)
- Per-defect uncertainty flags (LOW_CONFIDENCE, NOT_OBSERVABLE, etc.)
- Difficult case handling: overlapping onions, partial occlusion

### Dependencies
- Requires Phase 5b complete

### Guard Rails
- Hidden/internal defects remain NOT_OBSERVABLE
- No new defect types without annotated data

---

## Phase 7 — Size/Shape Measurement & Calibration

**Goal**: Physical measurements with calibrated uncertainty.

### Deliverables
- Reference object detection (standardized card, coin, or printed marker)
- Pixels-per-mm calibration computation
- Equivalent diameter, min/max axis in mm
- Uncertainty propagation: calibration error + segmentation error → diameter uncertainty
- Measurement confidence scoring
- Without calibration: pixel measurements only, clearly labelled

### Dependencies
- Requires Phase 5b complete
- Requires Phase 4 (calibration reference detection)

### Guard Rails
- **Never claim "mm accurate" without measured validation** (spec §6)
- Calibration uncertainty explicitly reported

---

## Phase 8 — Versioned Configurable Grading/Policy Engine

**Goal**: Government-customizable rules engine.

### Deliverables
- Policy JSON Schema with versioning
- Policy loader (assets + optional external config)
- RulesEngine implementation (pure Kotlin, testable)
- **MVP standard profile only** (e.g., AGMARK_Onion_Grade_A)
- Policy validation at load time
- GradingResult with grade, percentage, passed/failed conditions, manual-review flags, explanation
- Integration: QualityAttributes + PolicyConfig → GradingResult

### Dependencies to Add
| Dependency | Reason |
|------------|--------|
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | Policy config parsing |

### Guard Rails
- **AI model contains ZERO policy logic**
- Policy changes = config file swap, no code change
- All configurable items from spec §2, §10 supported
- Policy schema defined for MVP standard only; extensibility proven by adding second standard in future phase

---

## Phase 9 — Lot Inspection & Aggregate Results

**Goal**: Multi-sample lot grading.

### Deliverables
- Lot entity (multiple inspections/samples)
- Sampling policy execution (random, systematic, stratified)
- Aggregate statistics: grade distribution, defect prevalence, size distribution
- Lot-level pass/fail per policy
- Lot report generation

### Guard Rails
- Single-sample inspection (Phases 1-8) remains fully functional
- Lot logic is additive

---

## Phase 10 — Local Report + QR

**Goal**: Professional local PDF/digital report.

### Deliverables
- Report renderer (Compose → PDF or PDF library)
- All fields from PRD §10 / Spec §13
- QR code: compact payload (inspection ID + hash + policy version)
- Share/export via Android share sheet
- Report stored locally with inspection

### Dependencies to Evaluate
- PDF generation options (Compose-based vs library)
- QR encoding libraries

### Guard Rails
- No cloud upload
- QR contains minimal verification payload only

---

## Phase 11 — Optimization & Device Testing

**Goal**: Production-ready performance on target devices.

### Deliverables
- Measured benchmarks for all metrics in Architecture.md §10
- Model optimization: quantization, pruning, operator fusion
- Memory profiling, leak fixes
- Battery profiling per inspection
- APK size optimization (bundle)
- Device matrix testing (minSdk 26+)
- Cold/warm startup optimization

### Guard Rails
- **Targets are goals, not claims** (spec §17)
- No unmeasured numbers in documentation or UI

---

## Phase 12 — Optional Backend / Sync / Admin / Advanced Analytics

**Goal**: Extensibility points for future needs.

### Potential Items (only if explicit requirement proves needed)
- Backend synchronization (explicit requirement required per spec §3)
- Admin tools for policy management
- External sensor integration (NIR, weight, firmness)
- Advanced analytics / dashboards
- Multi-device / multi-user workflows

### Guard Rails
- **Do NOT add backend automatically** (spec §3)
- Each item requires explicit requirement proof

---

## Phase Dependency Graph

```mermaid
graph TD
    P0[Phase 0: Docs] --> P1[Phase 1: Android Foundation]
    P1 --> P2[Phase 2: Inspection UI]
    P1 --> P3[Phase 3: CameraX]
    P2 --> P4[Phase 4: Image Pipeline + Room]
    P3 --> P4
    P4 --> P5a[Phase 5a: AI Training]
    P4 --> P5b[Phase 5b: Mobile AI Integration]
    P5a --> P55[Phase 5.5: Real-World Validation]
    P5b --> P55
    P55 --> P6[Phase 6: Defect Intelligence]
    P4 --> P7[Phase 7: Measurement & Calibration]
    P6 --> P8[Phase 8: Rules Engine]
    P7 --> P8
    P8 --> P9[Phase 9: Lot Inspection]
    P8 --> P10[Phase 10: Reports]
    P10 --> P11[Phase 11: Optimization]
    P11 --> P12[Phase 12: Optional Backend]
```

---

## Phase Completion Criteria Template

Each phase is complete when:
1. All deliverables implemented and tested
2. No guard rail violations
3. Documentation updated (Architecture.md, Rules.md, Memory.md)
4. Code builds and passes lint
5. Developer approves

**No phase skipping. No early implementation.**