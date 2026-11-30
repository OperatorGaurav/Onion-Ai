# OnionAI — Development Rules & Constraints

## 1. Agent Working Style (Per Spec §22)

**The agent is a coding assistant, NOT an autonomous scope-expander.**

When developer asks for a feature:
1. **Inspect existing code first** — understand current implementation
2. **Read relevant docs and Memory** — align with documented decisions
3. **Make the smallest correct change** — no over-engineering
4. **Reuse existing code where appropriate** — don't duplicate
5. **Implement only the requested scope** — no future features
6. **Test/build when possible** — verify before reporting done
7. **Update Memory after meaningful milestones** — track runtime state

**Do not build future features just because they are described in the architecture.**

## 2. No Useless Code (Per Spec §4)

**Do not create speculative:**
- Services
- Repositories
- APIs
- Modules
- Interfaces
- Factories
- Adapters
- Wrappers
- Utility classes
- Cloud integrations
- Future sensor implementations

**Create extension points ONLY where a real variation is expected.**

**Prefer the smallest architecture that supports current requirements and clearly foreseeable changes.**

## 3. Dependency Policy (Per Spec §18)

Before adding ANY dependency:
1. **Identify the actual need** — what problem does it solve?
2. **Check whether Android/Kotlin already solves it** — stdlib, Jetpack, Compose
3. **Check existing dependencies** — don't duplicate capability
4. **Check maintenance/security/performance cost** — size, vulns, build time
5. **Add only if justified** — document the reason

**Every non-trivial dependency needs a reason.**

## 4. Technology Change Rule (Per Spec §20)

**Do not silently replace a chosen technology.**

For any proposed replacement, explain:
1. Current technology
2. Proposed technology
3. Why current choice is insufficient
4. Benefits
5. Performance impact
6. Binary/size impact
7. Maintenance impact
8. Security/privacy implications
9. Learning impact
10. Migration cost
11. Whether the change is actually necessary

**Then wait for developer approval.**

## 5. AI Boundaries (Per Spec §5, §10, §12)

### 5.1 Model Contains NO Government Policy
- AI/measurement pipeline produces **quality attributes with uncertainty**
- Grading policy (thresholds, formulas, grades) lives in **versioned configuration**
- Government threshold change = config change, NOT model retraining or UI rewrite

### 5.2 Uncertainty Handling is Mandatory
Phone RGB cannot reliably detect hidden/internal defects. Use explicitly:
- `UNCERTAIN`
- `NOT_OBSERVABLE`
- `MANUAL_REVIEW_RECOMMENDED`

**Never turn an uncertain model output into an apparently certain grade** (spec §12).

### 5.3 Model Selection Requires Measured Evidence (Per Spec §5)
No locking a model because an agent recommends it. Selection uses measured:
- Precision, recall, F1, segmentation metrics
- Latency, RAM, model size
- CPU/GPU/NPU performance
- Quantization behavior, operator compatibility
- Device support, robustness

**Never invent benchmark numbers.**

## 6. Performance Requirements (Per Spec §17)

**Performance is a requirement from the beginning.**

Measure where relevant:
- App startup
- Camera startup
- Capture latency
- Preprocessing
- Model inference
- Post-processing
- Database time
- Report generation
- RAM
- Battery
- Model size
- APK size

**Targets are goals, not claims. Never present unmeasured numbers.**

## 7. Error & Security Rules (Per Spec §19)

| Rule | Requirement |
|------|-------------|
| User-facing errors | Understandable, actionable |
| Heavy processing / AI inference | Never block UI thread (use coroutines + background executor) |
| Secrets | Do not commit API keys or secrets |
| Data upload | Do not upload inspection images without explicit requirement |
| Data collection | Collect minimal data |

## 8. Three-Person Ownership (Per Spec §21)

| Person | Domain | Key Interfaces They Own |
|--------|--------|-------------------------|
| **1 — Android** | Compose, CameraX, Room, reports, UX, Android performance | `mobile/app`, `mobile/feature/*`, `mobile/core/camera` (Phase 3+), `mobile/core/database` (Phase 4+), `mobile/core/image` (Phase 4+), `mobile/core/reports` (Phase 10+) |
| **2 — AI** | Data, annotation, CV, training, evaluation, model optimization, export | `ai/*`, `mobile/core/ml` (inference interface) |
| **3 — Standards/Integration** | Standards research, policy schema, rules engine, AI integration, lot calculations, validation, documentation | `rules/*`, `mobile/core/rules` (Phase 8+), policy ↔ AI contract |

**All three understand the interfaces between their components.**

## 9. Learning / Explanation Requirement (Per Spec §23)

**This is a learning-first project.**

For every important technical decision, explain:
- What it is
- Why we need it
- Why it was selected
- Alternatives considered
- Trade-offs
- What the developer should learn

**Do not over-explain trivial syntax.**

## 10. Measurement Honesty (Per Spec §6, §7)

| Rule | Requirement |
|------|-------------|
| Physical size | Must not be inferred as mm from pixels without calibration/reference |
| Calibration flow | Reference object → calibration → onion geometry → estimated mm → uncertainty |
| Claims | Never claim "mm accurate" until measured |
| Datasets | Do NOT claim large mandi dataset exists. Staged strategy: public → controlled → partner (if obtained) → challenge → synthetic (only after real gap) |
| Provenance | Every dataset must have provenance and usage/license information |
| Fabrication | Do not fabricate access to ICAR-DOGR, NHRDF, mandis, pilot partners |

## 11. Validation Standards (Per Spec §9)

- Training and test data MUST be separated
- Where possible, use source-disjoint or location-disjoint test data
- Measure appropriate metrics and perform failure analysis for:
  - Shadows, soil, reflections, low light
  - Overlap, unusual shape
  - Subtle damage, small sprouts, ambiguous rot
- Human baseline may compare multiple graders with AI-human agreement
- **Do not set arbitrary "AI must beat humans" claims**

## 12. Annotation Standards (Per Spec §8)

- CVAT may be used if appropriate
- Define: class taxonomy, annotation rules, difficult cases, quality-control sampling
- Second review / expert adjudication when available
- **Do not invent arbitrary annotation thresholds** (e.g., universal IoU requirement)
- Measure inter-annotator agreement with appropriate metric

## 13. Government Customization Mandate (Per Spec §2, §10)

The system MUST allow authorized organizations to change standards without rewriting the application:

| Configurable | Examples |
|--------------|----------|
| Size ranges | Min/max diameter per grade |
| Defect tolerances | Max area %, max count per defect type |
| Defect categories | Add/remove/rename defect types |
| Grade names | "Grade A", "Premium", "Export Grade", etc. |
| Mandatory conditions | "No rot allowed", "Min sample 10" |
| Formulas | Weighted scoring, percentile-based |
| Sampling policies | Random, systematic, stratified |
| Uncertainty thresholds | When to flag manual review |
| Report fields | Include/exclude sections |
| Standard versions | Versioned policy configs |
| Procurement schemes | MSP, market intervention, export |
| Regional rules | State-specific variations |
| Future sensors | NIR, weight, firmness integration points |
| Future assessment | New measurement approaches |

## 14. UI Simplicity (Per Spec §11)

**Main flow:** Home → New Inspection → Scan → Analyzing → Result → Report

**Keep to small number of screens:**
- Home
- Scan
- Result
- History

**No unnecessary:**
- Dashboards
- Technical AI controls
- Login/authentication
- Sensor configuration

## 15. Result Design Rules (Per Spec §12)

**Separate observations from decisions:**

| Section | Content |
|---------|---------|
| **Observations** | Sample count, estimated diameter, visible defect measurements, confidence/uncertainty |
| **Decision** | Grade and percentage |
| **Explanation** | Key rule conditions, manual-review flags |

**Uncertainty Flags (authoritative list — matches Architecture.md §4.1):**
- `LOW_CONFIDENCE`
- `NOT_OBSERVABLE`
- `MANUAL_REVIEW_RECOMMENDED`
- `CALIBRATION_MISSING`
- `OCCLUSION`
- `SHADOW_INTERFERENCE`

**Never turn uncertain model output into apparently certain grade.**

## 16. Report Rules (Per Spec §13)

| Element | Requirement |
|---------|-------------|
| Structure | Structured data → renderer → local PDF/digital |
| Required fields | Inspection ID, date/time, sample info, standard/policy name+version, measured attributes, grade/result, uncertainty flags, major defect findings, explanation |
| QR code | Compact identifier/verification payload only — NOT full report data |

## 17. Documentation Maintenance (Per Spec §15)

Create and maintain:
- `PRD.md` — what and why
- `Architecture.md` — technical architecture, stack, flow, interfaces
- `Rules.md` — agent/coding/dependency/performance/AI boundaries
- `Phases.md` — incremental development plan
- `Design.md` — UI/UX
- `Memory.md` — runtime project state (created when coding begins, NOT during initial documentation)

## 18. Definition of "Best" (Per Spec §25)

**Best does not mean most libraries or most complexity.**

For this project, best means:
- Correct
- Measurable
- Optimized
- Maintainable
- Understandable
- Offline-first
- Configurable
- Testable
- Extensible
- Minimal unnecessary dependencies
- Appropriate for actual hardware

**Final principle:**
> Simple for the user. Modular for engineers. Configurable for government. Offline-first. Evidence-driven. Performance-conscious. No invented claims. No useless code.

## 19. No Useless Code (Permanent Principle)

**NO USELESS CODE.** Every implementation must have a current requirement or a clearly demonstrated architectural purpose. Do not create speculative code, modules, interfaces, wrappers, utilities, services or dependencies.

## 20. Algorithm Selection Principle

When multiple suitable algorithms or implementations exist, select the best appropriate option for OnionAI based on correctness, measurable performance, memory usage, reliability, compatibility, maintainability and evidence. Do not keep an inferior approach merely because it is easier to code.

## 21. Architecture Complexity Principle

Do not make architecture more complex unless the requirement justifies it. Prefer the smallest architecture that supports current requirements and clearly foreseeable changes.