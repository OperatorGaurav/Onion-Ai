# OnionAI — Master Agent Specification
## OpenCode + Android Studio

Use this as the master specification for the OnionAI project. Read it before making substantial changes.

## 1. Project Goal

Build a simple Android app for SIH 26031 onion quality assessment, with an advanced internal system:

Camera + flash → image validation → onion/defect analysis → measurements → uncertainty check → configurable rules → grade → local report.

The UI must stay simple. The architecture must be modular, configurable and optimized.

## 2. Critical Requirement — Government Customization

The system must allow authorized organizations to change standards without rewriting the whole application.

Possible changes:
- size ranges
- defect tolerances
- defect categories
- grade names
- mandatory conditions
- formulas
- sampling policies
- uncertainty/manual-review thresholds
- report fields
- standard versions
- procurement schemes
- regional rules
- future sensor-based measurements
- future assessment approaches

Separate:

WHAT CAN BE MEASURED
from
HOW THOSE MEASUREMENTS ARE INTERPRETED.

Architecture:

Camera/Image
→ CV/AI
→ Quality Attributes
→ Validation/Uncertainty
→ Versioned Policy
→ Rules Engine
→ Grade/Decision
→ Report

The AI must NOT contain government grading policy.

A government threshold change should normally require changing a policy/configuration, not retraining the model or rewriting the UI.

## 3. Technology Stack — Default Project Decisions

### Android
- Kotlin — native modern Android development, null safety, coroutines, strong tooling.
- Jetpack Compose — native declarative UI, simpler maintenance for our small UI.
- Material 3 — standard Android design components/accessibility.
- CameraX — standard Android camera abstraction for preview, capture and analysis.
- Room + SQLite — structured local offline persistence with compile-time query checks.
- Kotlin Coroutines — asynchronous work without blocking UI.
- Kotlin Flow / StateFlow — reactive state for Compose.
- Pragmatic MVVM + layered architecture — separation and testability without excessive Clean Architecture.

Do not replace these with Flutter, React Native, Java, third-party UI/state frameworks, etc. without a documented engineering reason.

### AI / Computer Vision
- Python
- PyTorch
- OpenCV only where it provides a real benefit; use simpler native/Python APIs otherwise.

### Mobile AI runtime
Do NOT lock this before the actual model is known.
Evaluate suitable candidates such as:
- ONNX Runtime
- LiteRT / TensorFlow Lite
- another justified Android-compatible runtime

Choose using measured accuracy, latency, RAM, model size, operator compatibility, quantization and device support.

### Reports
Local report generation for MVP.

### Backend
None for MVP.

Do NOT automatically add:
- Supabase
- Firebase
- Appwrite
- cloud AI
- mandatory authentication
- mandatory internet
- blockchain

Add a backend only after an explicit requirement proves it is needed.

## 4. No Useless Code

Do not create speculative:
- services
- repositories
- APIs
- modules
- interfaces
- factories
- adapters
- wrappers
- utility classes
- cloud integrations
- future sensor implementations

Create extension points only where a real variation is expected.

Prefer the smallest architecture that supports current requirements and clearly foreseeable changes.

## 5. AI Strategy

Primary investigation: instance segmentation because individual onions and localized visible defects may need to be measured.

Candidate architectures may include lightweight YOLO segmentation models, RT-DETR-style candidates, or other justified segmentation models.

Do not lock a model because an AI agent recommends it.

Model selection must use measured:
- precision
- recall
- F1
- segmentation metrics
- latency
- RAM
- model size
- CPU/GPU/NPU performance
- quantization behavior
- robustness

Never invent benchmark numbers.

### Important limitation

Phone RGB must not be claimed to reliably detect hidden/internal defects unless validated. Use:
- uncertain
- not observable
- manual review recommended

when appropriate.

## 6. Measurement

Physical size must not be inferred as millimetres from pixels without calibration/reference.

Possible flow:

Reference object → calibration → onion geometry → estimated mm → uncertainty.

Never claim “mm accurate” until measured.

## 7. Data Strategy

Do NOT claim that we already have a large mandi dataset.

Use an honest staged strategy:

1. Public/licensed/research datasets.
2. Controlled smartphone data collected when available.
3. Partner/mandi data if access is actually obtained.
4. Challenge/hard-example data.
5. Synthetic augmentation only after a real data gap is demonstrated.

Every dataset must have provenance and usage/license information.

Do not fabricate access to ICAR-DOGR, NHRDF, mandis or pilot partners.

## 8. Annotation

CVAT may be used if appropriate.

Define:
- class taxonomy
- annotation rules
- difficult cases
- quality-control sampling
- second review/expert adjudication when available

Do not invent arbitrary annotation thresholds such as a universal IoU requirement.

Measure inter-annotator agreement with an appropriate metric.

## 9. Validation

Training and test data must be separated.

Where possible, use source-disjoint or location-disjoint test data.

Measure appropriate metrics and perform failure analysis for:
- shadows
- soil
- reflections
- low light
- overlap
- unusual shape
- subtle damage
- small sprouts
- ambiguous rot

Human baseline may compare multiple graders with AI-human agreement.

Do not set arbitrary “AI must beat humans” claims.

## 10. Rules / Standards

The rules engine must be versioned and configurable.

Architecture should allow future profiles for:
- procurement
- AGMARK-related requirements
- e-NAM workflows
- export requirements
- organization-specific rules

Start with one clearly documented target standard/profile for the MVP.

Some standard parameters may require laboratory or specialized sensors and cannot be claimed as camera-measurable.

Represent capability explicitly:
- camera-measurable
- sensor-required
- laboratory-required
- not assessed

## 11. Simple UI

Main flow:

Home → New Inspection → Scan → Analyzing → Result → Report

Keep the main UI to a small number of screens:
- Home
- Scan
- Result
- History

No unnecessary dashboards, technical AI controls, login or sensor configuration in MVP.

## 12. Result Design

Separate observations from decisions.

Example:

Observations:
- sample count
- estimated diameter
- visible defect measurements
- confidence/uncertainty

Decision:
- Grade and percentage

Explanation:
- key rule conditions
- manual-review flags

Never turn an uncertain model output into an apparently certain grade.

## 13. Reports

Structured inspection data → report renderer → local PDF/digital report.

Include:
- inspection ID
- date/time
- sample information
- standard/policy name and version
- measured attributes
- grade/result
- uncertainty/manual-review flags
- major defect findings
- explanation

QR should contain a compact identifier/verification payload, not unnecessary report data.

## 14. Repository Structure

Preferred direction:

OnionAI/
├── mobile/
│   ├── app/
│   ├── core/
│   │   ├── camera/
│   │   ├── ml/
│   │   ├── database/
│   │   ├── image/
│   │   ├── reports/
│   │   └── common/
│   ├── feature/
│   │   ├── home/
│   │   ├── inspection/
│   │   ├── capture/
│   │   ├── results/
│   │   └── history/
│   └── tests/
├── ai/
│   ├── datasets/
│   ├── annotations/
│   ├── training/
│   ├── evaluation/
│   ├── export/
│   └── models/
├── rules/
│   ├── schemas/
│   ├── standards/
│   └── examples/
├── docs/
│   ├── PRD.md
│   ├── Architecture.md
│   ├── Rules.md
│   ├── Phases.md
│   ├── Design.md
│   └── Memory.md
└── README.md

This is a predefined direction, not permission to create every directory immediately.

## 15. Documentation

Create and maintain:
- PRD.md — what and why
- Architecture.md — technical architecture, stack, flow, interfaces
- Rules.md — agent/coding/dependency/performance/AI boundaries
- Phases.md — incremental development plan
- Design.md — UI/UX
- Memory.md — runtime project state

Do NOT create Memory.md during initial documentation. Create it when coding begins.

## 16. Development Phases

Phase 0 — documentation and repository foundation.

Phase 1 — Android foundation:
Kotlin, Compose, Material 3, architecture, navigation, Home.

Phase 2 — simple inspection UI:
New Inspection, Scan placeholder, Result placeholder, History placeholder, dummy data.

Phase 3 — CameraX:
permissions, preview, flash, capture, orientation and errors.

Phase 4 — image pipeline:
validation, resizing, preprocessing, quality checks, memory efficiency.

Phase 5 — AI baseline:
dataset, annotation, training, evaluation, export, mobile integration.

Phase 5.5 — real-world validation:
held-out data, challenge cases, failure analysis, human comparison.

Phase 6 — visible defect intelligence.

Phase 7 — size/shape measurement and calibration.

Phase 8 — versioned configurable grading/policy engine.

Phase 9 — lot inspection and aggregate results.

Phase 10 — local report + QR.

Phase 11 — optimization and device testing.

Phase 12 — optional backend/synchronization, admin tools, external sensors and advanced analytics.

Do not implement future phases early.

## 17. Performance

Performance is a requirement from the beginning.

Measure where relevant:
- app startup
- camera startup
- capture latency
- preprocessing
- model inference
- post-processing
- database time
- report generation
- RAM
- battery
- model size
- APK size

Targets are goals, not claims. Never present unmeasured numbers.

## 18. Dependency Policy

Before adding a dependency:
1. Identify the actual need.
2. Check whether Android/Kotlin already solves it.
3. Check existing dependencies.
4. Check maintenance/security/performance cost.
5. Add only if justified.

Every non-trivial dependency needs a reason.

## 19. Error and Security Rules

Errors shown to users must be understandable and actionable.

Heavy processing and AI inference must never block the UI thread.

Do not commit API keys or secrets.

Do not upload inspection images without an explicit requirement.

Collect minimal data.

## 20. Technology Change Rule

Do not silently replace a chosen technology.

For any proposed replacement, explain:
1. current technology
2. proposed technology
3. why current choice is insufficient
4. benefits
5. performance impact
6. binary/size impact
7. maintenance impact
8. security/privacy implications
9. learning impact
10. migration cost
11. whether the change is actually necessary

Then wait for developer approval.

## 21. Three-Person Ownership

Person 1 — Android:
Compose, CameraX, Room, reports, UX, Android performance.

Person 2 — AI:
data, annotation, CV, training, evaluation, model optimization, export.

Person 3 — Standards/Integration:
standards research, policy schema, rules engine, AI integration, lot calculations, validation, documentation.

All three understand the interfaces between their components.

## 22. Agent Working Style

The agent is a coding assistant, NOT an autonomous scope-expander.

When the developer asks for a feature:
- inspect existing code first
- read relevant docs and Memory
- make the smallest correct change
- reuse existing code where appropriate
- implement only the requested scope
- test/build when possible
- update Memory after meaningful milestones

Do not build future features just because they are described in the architecture.

## 23. Explanation / Learning Requirement

This is a learning-first project.

For every important technical decision, explain:
- what it is
- why we need it
- why it was selected
- alternatives
- trade-offs
- what the developer should learn

Do not over-explain trivial syntax.

## 24. First Agent Action

When this specification is supplied to OpenCode:

1. Inspect the repository.
2. Create `docs/` if necessary.
3. Create:
   - PRD.md
   - Architecture.md
   - Rules.md
   - Phases.md
   - Design.md
4. Populate them from this specification.
5. Check for contradictions.
6. Report the resulting structure and important assumptions.
7. Do NOT create Memory.md yet.
8. Do NOT build the application yet.
9. Do NOT add cloud services or speculative dependencies.
10. Wait for the developer's next instruction.

## 25. Definition of Best

Best does not mean the most libraries or most complexity.

For this project, best means:
- correct
- measurable
- optimized
- maintainable
- understandable
- offline-first
- configurable
- testable
- extensible
- minimal unnecessary dependencies
- appropriate for actual hardware

Final principle:

> Simple for the user. Modular for engineers. Configurable for government. Offline-first. Evidence-driven. Performance-conscious. No invented claims. No useless code.
