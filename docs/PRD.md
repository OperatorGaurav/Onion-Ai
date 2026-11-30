# OnionAI — Product Requirements Document

## 1. Problem Statement

Build a simple Android application for **SIH 26031: Onion Quality Assessment** that enables field operators and procurement officers to assess onion quality using a smartphone camera. The app must produce a local inspection report with a grade based on configurable government standards.

## 2. Target Users

- **Primary**: Field operators at mandis/procurement centres — non-technical, need simple workflow
- **Secondary**: Procurement officers — review aggregate lot results
- **Tertiary**: Standards bodies — define and version grading policies

## 3. Core Value Proposition

**Simple for the user. Modular for engineers. Configurable for government.**

- Camera + flash → image validation → onion/defect analysis → measurements → uncertainty check → configurable rules → grade → local report
- Government standards (size ranges, defect tolerances, grade names, mandatory conditions, formulas, sampling policies, uncertainty thresholds) change via configuration, not code rewrites
- AI/measurement pipeline separated from grading policy

## 4. MVP Scope (Phase 0–10)

### 4.1 Included

| Feature | Description |
|---------|-------------|
| Camera capture | CameraX preview, flash, capture, orientation handling |
| Image validation | Validated image quality checks (blur, exposure, occlusion, reference object) |
| Onion detection | Instance segmentation (onions + visible defects) |
| Visible defect analysis | Sprouts, rot, mechanical damage, skin defects — measurable from RGB |
| Size/shape estimation | Equivalent diameter, min/max axis — with calibration reference |
| Uncertainty flags | Low confidence, not observable, manual review recommended |
| Configurable grading | Versioned policy engine (size ranges, defect tolerances, grade names) |
| Local report | PDF/digital with inspection ID, date, standard version, measurements, grade, flags, QR |
| History | Local list of past inspections |

### 4.2 Explicitly Excluded from MVP

- Backend/cloud services (Firebase, Supabase, Appwrite)
- Authentication / user accounts
- Mandatory internet connectivity
- Dashboards, analytics, technical AI controls
- Sensor configuration (multispectral, NIR, weight, firmness)
- Hidden/internal defect detection (phone RGB cannot reliably detect these)
- "mm accurate" claims without measured calibration validation
- Mandi dataset access claims, pilot partner claims, benchmark numbers
- Lot-level aggregation (Phase 9)
- External sensor integration (Phase 12)

## 5. Non-Functional Requirements

| Requirement | Target |
|-------------|--------|
| Offline-first | All core functions work without internet |
| Performance | Measured from start; targets are goals, not claims |
| Configurability | Government policy changes via config, not model retraining or UI rewrite |
| Extensibility | Future AI models, sensors, measurement types pluggable |
| Minimal dependencies | No useless/speculative code (spec §4) |
| Honest claims | No invented datasets, accuracy, mandi access, pilot partners |

## 6. Success Criteria (Honest, Measurable)

- App launches, captures image, runs analysis, shows result, generates local report
- Grading policy loads from versioned configuration
- Uncertainty flags appear when model confidence is low or measurement is not observable
- No "mm accurate" claims without calibration validation
- No fabricated benchmark numbers in documentation or UI

## 7. Data Strategy (Per Spec §7)

Staged, honest approach:
1. Public/licensed/research datasets (provenance + license tracked)
2. Controlled smartphone data collected when available
3. Partner/mandi data if access actually obtained
4. Challenge/hard-example data
5. Synthetic augmentation only after real data gap demonstrated

## 8. Measurement Capability Representation

Every quality parameter explicitly labelled:
- **camera-measurable** — visible from RGB (size, shape, surface defects)
- **sensor-required** — needs NIR, weight, firmness, etc.
- **laboratory-required** — chemical, microbiological
- **not assessed** — out of scope

## 9. Result Design (Per Spec §12)

**Separate observations from decisions:**

```
Observations:
- Sample count
- Estimated diameter (with uncertainty)
- Visible defect measurements (with confidence)
- Confidence/uncertainty per measurement

Decision:
- Grade and percentage

Explanation:
- Key rule conditions triggered
- Manual-review flags
```

Never turn uncertain model output into an apparently certain grade.

## 10. Report Contents (Per Spec §13)

- Inspection ID, date/time
- Sample information
- Standard/policy name and version
- Measured attributes (with uncertainty)
- Grade/result
- Uncertainty/manual-review flags
- Major defect findings
- Explanation (rule conditions)
- QR code: compact identifier/verification payload only

## 11. Government Customization (Per Spec §2, §10)

Authorized organizations must be able to change without rewriting application:
- Size ranges, defect tolerances, defect categories, grade names
- Mandatory conditions, formulas, sampling policies
- Uncertainty/manual-review thresholds
- Report fields, standard versions, procurement schemes
- Regional rules, future sensor-based measurements, future assessment approaches

Achieved via **versioned configurable rules engine** (Phase 8) — AI model contains NO government policy.