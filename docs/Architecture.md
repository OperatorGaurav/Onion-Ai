# OnionAI — Technical Architecture

## 1. Technology Stack (Per Spec §3)

### Android Application
| Layer | Choice | Rationale |
|-------|--------|-----------|
| Language | Kotlin 2.2.10 | Modern, null safety, coroutines, strong tooling |
| UI | Jetpack Compose + Material 3 | Declarative, simpler maintenance, native Android |
| Camera | CameraX (planned, Phase 3) | Standard Android abstraction for preview, capture, analysis |
| Local DB | Room + SQLite (planned, Phase 4) | Structured offline persistence, compile-time query checks |
| Serialization | Kotlin Serialization (planned, Phase 8) | Policy/config JSON parsing, type-safe models |
| Async | Kotlin Coroutines + Flow/StateFlow | Non-blocking UI, reactive state for Compose |
| Architecture | Pragmatic MVVM + layered | Separation and testability without excessive Clean Architecture |
| Build | Gradle KTS, AGP 9.4.0, Gradle 9.6.0 | Standard Android toolchain |

**Do not replace** with Flutter, React Native, Java, third-party UI/state frameworks without documented engineering reason (spec §3).

### AI / Computer Vision (Development)
| Component | Choice | Notes |
|-----------|--------|-------|
| Language | Python | Standard ML ecosystem |
| Framework | PyTorch | Primary investigation: instance segmentation |
| CV Utils | OpenCV | Only where it provides real benefit; prefer simpler native/Python APIs |

### Mobile AI Runtime (NOT YET SELECTED — Per Spec §3)
Candidates to evaluate **when model is known**:
- ONNX Runtime
- LiteRT / TensorFlow Lite
- Another justified Android-compatible runtime

**Selection criteria (measured, not claimed):**
- Precision, recall, F1, segmentation metrics
- Latency, RAM, model size
- CPU/GPU/NPU performance
- Quantization behavior, operator compatibility
- Device support, robustness

**Never lock a model because an AI agent recommends it** (spec §5).

## 2. High-Level Data Flow Pipeline

```
┌─────────────┐    ┌──────────┐    ┌──────────────────┐    ┌─────────────────┐
│   Camera    │───▶│  Image   │───▶│   CV / AI        │───▶│  Quality        │
│   (CameraX) │    │Validation│    │  (Segmentation)  │    │  Attributes     │
└─────────────┘    └──────────┘    └──────────────────┘    └────────┬────────┘
                                                                     │
                              ┌──────────────────────────────────────┘
                              ▼
                     ┌─────────────────┐    ┌─────────────────┐
                     │ Validation /    │───▶│  Versioned      │
                     │ Uncertainty     │    │  Policy Config  │
                     └─────────────────┘    └────────┬────────┘
                                                      │
                              ┌───────────────────────┘
                              ▼
                     ┌─────────────────┐    ┌─────────────────┐
                     │  Rules Engine   │───▶│  Grade /        │
                     │  (Configurable) │    │  Decision       │
                     └─────────────────┘    └────────┬────────┘
                                                      │
                              ┌───────────────────────┘
                              ▼
                     ┌─────────────────┐
                     │  Local Report   │
                     │  (PDF/Digital)  │
                     └─────────────────┘
```

**Key Architectural Principle (Spec §2, §10):**
> **WHAT CAN BE MEASURED** is separated from **HOW THOSE MEASUREMENTS ARE INTERPRETED**.

- **AI/Measurement Layer**: Produces quality attributes with uncertainty (diameter, defect areas, confidence)
- **Policy Layer**: Versioned configuration defining thresholds, formulas, grades
- **Rules Engine**: Applies policy to attributes → decision
- **AI model contains NO government grading policy** (spec §5)

## 3. Module Structure (Target — Per Spec §14)

```
OnionAI/
├── mobile/
│   ├── app/                    # Application entry, DI, navigation
│   ├── core/
│   │   ├── camera/             # CameraX wrapper, preview, capture (Phase 3+)
│   │   ├── ml/                 # Mobile inference runtime abstraction (Phase 5b+)
│   │   ├── database/           # Room entities, DAOs, repositories (Phase 4+)
│   │   ├── image/              # Validation, preprocessing, calibration (Phase 4+)
│   │   └── reports/            # Report renderer, PDF generation (Phase 10+)
│   ├── feature/
│   │   ├── home/               # Home screen, new inspection entry
│   │   ├── inspection/         # Inspection flow coordinator
│   │   ├── capture/            # Scan screen, camera UI
│   │   ├── results/            # Result screen, grade display
│   │   └── history/            # History list, detail view
│   └── tests/                  # Integration, UI tests
├── ai/
│   ├── datasets/               # Dataset management, provenance
│   ├── annotations/            # CVAT configs, annotation rules, QA
│   ├── training/               # Training scripts, configs, experiments
│   ├── evaluation/             # Metrics, failure analysis, human baseline
│   ├── export/                 # Model export, quantization, validation
│   └── models/                 # Model registry, versioned artifacts
├── rules/
│   ├── schemas/                # Policy JSON Schema, versioning
│   ├── standards/              # Standard profiles (AGMARK, e-NAM, export, org-specific)
│   └── examples/               # Example policy configs
└── docs/
    ├── PRD.md
    ├── Architecture.md
    ├── Rules.md
    ├── Phases.md
    ├── Design.md
    └── Memory.md (created when coding begins)
```

**Current state**: Single `app` module only. Multi-module migration deferred until Phase 4+ when boundaries are proven necessary. Phase 1–3 use single `app` module with package-based organization.

### 3.1 Android startup and local readiness

`MainActivity` installs AndroidX SplashScreen before `super.onCreate()` and uses a static OnionAI mark. The native splash theme hands off to Compose with the same dark-green window background; it is not held open for disk work.

The application-scoped `StartupViewModel` reads `StartupPreferences.introCompleted`, then awaits the first successful emission from `InspectionRepository.observeInspections()`. That Room Flow distinguishes a genuinely empty history from a read that has not completed. Its initial list is passed into `AppNavHost` so Home does not briefly render the initial empty placeholder before Room emits. Errors remain retryable and cancellation is rethrown.

`StartupRoot` owns the startup branch. It composes the navigation host only after readiness, then stays in the ready state for the life of that ViewModel. The existing `rememberNavController()` therefore remains composed while the Activity backgrounds and resumes. Process recreation creates a new coordinator and repeats the preference/readiness checks; any navigation restoration is limited to Compose Navigation's existing saved-state support.

When `intro_completed` is false, `StartupViewModel` selects one Compose scene before the first Room read. It uses the three supplied camera-feed WebPs in a full-screen scan composition, then fades the OnionAI logo/brand reveal over the final feed. `IntroductionTimeline` is the single monotonic 6-second clock: feed 1 runs from 0.3–1.8 seconds, feed 2 from 1.8–3.2, feed 3 from 3.2–4.6, and the brand reveal completes at 6 seconds. Ken Burns scaling, 350 ms feed crossfades, high-quality image filtering, flash overlays, viewfinder, scan line and coordinate-derived illustrative boxes follow that clock. The overlay labels and scores are startup-only prototype artwork and are not model results.

The single **Skip** action advances one stage at a time; only a tap on the final brand stage completes the introduction. Intermediate skips do not write the preference. Skip on the final stage and automatic completion share one guarded completion operation. The coordinator writes `intro_completed = true` first; only after that succeeds does it show the existing local loading state and await Room's first inspection-summary emission. A failed preference write stays on the final screen and offers Retry. The per-stage monotonic clock runs only while the lifecycle is STARTED and its elapsed value is saveable across configuration changes; foreground return resumes the same stage position. If the process is destroyed before completion, a later launch may start again at feed 1; a persisted completion bypasses the animation and enters the existing startup loader/readiness path.

## 4. Key Interfaces & Boundaries

### 4.1 AI Output → Policy Input (Quality Attributes)

```kotlin
// Raw model output only — defined in mobile/core/ml/
data class ModelOutput(
    val boxes: List<RectF>,           // [x1, y1, x2, y2] normalized 0–1
    val masks: List<Bitmap>?,         // segmentation masks (same order as boxes)
    val scores: List<Float>,          // confidence per detection
    val classIds: List<Int>,          // class index per detection
    val classNames: List<String>      // ["onion", "sprout", "rot", "damage", "skin_defect"]
)

// Post-processed quality attributes — defined in mobile/core/image/
data class QualityAttributes(
    val sampleCount: Int,
    val onions: List<OnionMeasurement>,
    val calibration: CalibrationResult?,
    val imageQuality: ImageQualityMetrics,
    val timestamp: Instant
)
```

**Measurement, calibration, and uncertainty computation happen in `mobile/core/image` (post-processing), NOT in the AI inference interface. This keeps the AI contract stable across model changes.**

Detailed `OnionMeasurement`, `DefectMeasurement`, `CalibrationResult`, `ImageQualityMetrics`, and `UncertaintyFlag` data models are defined during their implementation phases (Phase 4, 7, 8) when requirements are concrete. They are not frozen in this documentation.

### 4.2 Policy Configuration (Versioned, in `rules/standards/`)
```json
{
  "policyVersion": "1.0.0",
  "standardName": "AGMARK_Onion_Grade_A",
  "sizeGrades": [
    { "grade": "Large", "minDiameterMm": 70, "maxDiameterMm": 90 },
    { "grade": "Medium", "minDiameterMm": 50, "maxDiameterMm": 69 },
    { "grade": "Small", "minDiameterMm": 30, "maxDiameterMm": 49 }
  ],
  "defectTolerances": {
    "SPROUT": { "maxAreaPercent": 2, "maxCount": 1 },
    "ROT": { "maxAreaPercent": 0, "maxCount": 0 },
    "MECHANICAL_DAMAGE": { "maxAreaPercent": 5, "maxCount": 2 },
    "SKIN_DEFECT": { "maxAreaPercent": 10, "maxCount": 3 }
  }
}
```

*Full policy schema (mandatory conditions, uncertainty thresholds, report fields, migration strategy) defined during Phase 8 implementation based on the selected MVP standard. This documentation shows conceptual structure only.*

### 4.3 Rules Engine Interface
```kotlin
// Conceptual — defined in mobile/core/rules/
interface RulesEngine {
    fun evaluate(attributes: QualityAttributes, policy: PolicyConfig): GradingResult
}

data class GradingResult(
    val grade: String,
    val gradePercentage: Float,
    val passedConditions: List<String>,
    val failedConditions: List<String>,
    val manualReviewFlags: List<ManualReviewFlag>,
    val explanation: String
)
```

*`PolicyConfig` deserialization and schema migration strategy defined in Phase 8.*

## 5. Measurement Capability Matrix (Per Spec §10)

| Parameter | Measurability | Method | Uncertainty |
|-----------|---------------|--------|-------------|
| Equivalent diameter | camera-measurable | Segmentation + calibration reference | ±5mm (target) |
| Shape (min/max axis) | camera-measurable | Segmentation + calibration | ±3mm |
| Sprouts (visible) | camera-measurable | Instance segmentation | Area-based |
| Rot (visible surface) | camera-measurable | Instance segmentation | Area-based |
| Mechanical damage | camera-measurable | Instance segmentation | Area-based |
| Skin defects | camera-measurable | Instance segmentation | Area-based |
| Internal rot | not observable | Requires cutting/sensor | N/A |
| Chemical residue | laboratory-required | Lab test | N/A |
| Firmness | sensor-required | Penetrometer | N/A |
| Weight | sensor-required | Scale | N/A |
| Dry matter | laboratory-required | Oven drying | N/A |

**Never claim "mm accurate" until measured** (spec §6).

## 6. Calibration Flow (Per Spec §6)

```
Reference Object (known size)
    → Detect in image
    → Compute pixels-per-mm
    → Apply to onion geometry
    → Estimated mm + uncertainty
    ↓ (if detection fails or confidence low)
Pixel-relative measurements only + CALIBRATION_MISSING flag
```

Calibration is mandatory for physical measurements. Without it, only pixel-relative measurements available.

## 7. Data Persistence (Initial offline implementation — Room + SQLite)

The Android app currently stores inspection sessions and captured-image metadata in a
version-1 Room database. The application-scoped database is accessed through the
existing manual `AppModule` setup. The current schema intentionally contains only
inspections and captures; sample measurements, defects, policy configuration, and
calibration records remain future work.

| Entity | Purpose |
|--------|---------|
| Inspection | ID, creation time, current status |
| Capture | Inspection-linked private image path, capture time, encoded dimensions, EXIF rotation |

The one-time introduction flag is a separate Preferences DataStore value in `files/datastore/onionai_startup_preferences.preferences_pb`. It is installation-local by product semantics and is excluded by exact file path from legacy backup, Android 12+ cloud backup, and device transfer. Inspection database and image files retain their existing backup eligibility.

## 8. Report Generation

- **Input**: Structured inspection data (Inspection + Samples + Defects + Policy + GradingResult)
- **Renderer**: Compose-based or PDF library (evaluated in Phase 10)
- **Output**: Local PDF + digital (JSON) copy
- **QR**: Compact verification payload (format TBD in Phase 10 — inspection ID, policy version, timestamp, integrity hash). Exact encoding (JSON/CBOR), hash algorithm, and key management deferred until verification requirements are established.

## 9. AI Model Interface Abstraction

```kotlin
// mobile/core/ml/InferenceEngine.kt (conceptual)
interface InferenceEngine {
    fun analyze(image: Bitmap): ModelOutput
    fun getModelMetadata(): ModelMetadata
    fun getInputSpec(): InputSpec
    fun warmup()
    fun release()
}

data class InputSpec(
    val inputSize: IntSize,
    val mean: FloatArray,
    val std: FloatArray,
    val letterbox: Boolean
)

data class ModelMetadata(
    val modelVersion: String,
    val inputSize: IntSize,
    val classes: List<String>,           // onion, sprout, rot, damage, skin_defect
    val isSegmentation: Boolean,
    val runtime: String                  // "ONNX", "LiteRT", etc.
)
```

**Runtime selection deferred** until model exists and benchmarks measured.

## 10. Performance Measurement Points (Per Spec §17)

| Metric | Measurement Point |
|--------|-------------------|
| App startup | `Application.onCreate` → first frame |
| Camera startup | `ProcessCameraProvider.bindToLifecycle` → preview visible |
| Capture latency | Shutter press → image available |
| Preprocessing | Validation + resize + normalize |
| Model inference | `InferenceEngine.analyze()` |
| Post-processing | NMS, measurement calc, uncertainty |
| Database time | Room insert/query |
| Report generation | Data → PDF |
| RAM peak | Profiler during inference |
| Battery | Per-inspection drain |
| Model size | On-device .onnx/.tflite size |
| APK size | Bundle analyzer |

**Targets are goals, not claims. Never present unmeasured numbers** (spec §17).

## 11. Dependency Policy (Per Spec §18)

Before adding ANY dependency:
1. Identify actual need
2. Check Android/Kotlin stdlib / Jetpack
3. Check existing dependencies
4. Check maintenance/security/performance cost
5. Add only if justified

Every non-trivial dependency needs a documented reason.

## 12. Error & Security Rules (Per Spec §19)

- User errors: understandable, actionable
- Heavy processing/AI inference: never block UI thread (coroutines + background executor)
- No committed API keys or secrets
- No image uploads without explicit requirement
- Minimal data collection

## 13. Technology Change Rule (Per Spec §20)

Any proposed replacement requires 11-point analysis:
1. Current technology
2. Proposed technology
3. Why current is insufficient
4. Benefits
5. Performance impact
6. Binary/size impact
7. Maintenance impact
8. Security/privacy implications
9. Learning impact
10. Migration cost
11. Whether change is actually necessary

**Then wait for developer approval.**

## 14. Three-Person Ownership (Per Spec §21)

| Role | Responsibilities |
|------|------------------|
| **Person 1 — Android** | Compose, CameraX, Room, reports, UX, Android performance |
| **Person 2 — AI** | Data, annotation, CV, training, evaluation, model optimization, export |
| **Person 3 — Standards/Integration** | Standards research, policy schema, rules engine, AI integration, lot calculations, validation, documentation |

All three understand interfaces between components.

### Interface Ownership (Current Target)

| Interface | Owner |
|-----------|-------|
| `mobile/app`, `mobile/feature/*` | Person 1 |
| `mobile/core/camera` (Phase 3+) | Person 1 |
| `mobile/core/database` (Phase 4+) | Person 1 |
| `mobile/core/image` (Phase 4+) | Person 1 |
| `mobile/core/reports` (Phase 10+) | Person 1 |
| `mobile/core/ml` (inference interface) | Person 1 & 2 (shared) |
| `ai/*` | Person 2 |
| `rules/*`, `mobile/core/rules` (Phase 8+) | Person 3 |
| Policy ↔ AI contract | Person 2 & 3 (shared) |
