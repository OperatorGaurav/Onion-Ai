# OnionAI — UI/UX Design

## 1. Design Principles

| Principle | Application |
|-----------|-------------|
| **Simple for the user** | 4 screens max, no technical jargon, clear actions |
| **Offline-first** | No login, no mandatory sync, all core features work offline |
| **Accessible** | Material 3 accessibility defaults, content descriptions, scalable text |
| **Honest uncertainty** | Never mask low confidence as certainty; show flags clearly |
| **Configurable for government** | Policy-driven labels, thresholds, report fields — no code changes |
| **Performance-conscious** | No blocking animations, lazy loading, background processing |

---

## 2. Screen Flow

```
┌─────────┐     ┌──────────────┐     ┌───────┐     ┌───────────┐     ┌────────┐     ┌─────────┐
│  Home   │────▶│ New Inspection│────▶│ Scan  │────▶│ Analyzing │────▶│ Result │────▶│ Report  │
└─────────┘     └──────────────┘     └───────┘     └───────────┘     └────────┘     └─────────┘
     │               │                  │           │              │          │
     ▼               ▼                  ▼           ▼              ▼          ▼
   History ◀──────────────────────────────────────────────────────────────────┘
```

**Main flow**: Home → New Inspection → Scan → Analyzing → Result → Report
**Secondary**: Home ↔ History (bidirectional)

### Startup handoff (one-time introduction)

- Android's static system splash uses a dark-green background and the local OnionAI onion mark, then promptly hands off to Compose.
- A compact Compose loading state appears while the first local inspection-summary read is pending, including on cold starts after the introduction preference is complete. It uses an indeterminate indicator and makes no AI or progress-percentage claims.
- If `intro_completed` is false, one full-screen scan animation plays before the local startup read. Three local WebP camera feeds run from 0.3–1.8, 1.8–3.2, and 3.2–4.6 seconds, followed by the brand reveal through 6.0 seconds. A shared monotonic timeline drives the crossfades, zoom, high-quality photo filtering, viewfinder, scanning line, flash, illustrative boxes, logo and progress bar.
- One **Skip** button advances exactly one stage at a time. Skipping the third feed reveals the brand; skipping the brand completes the introduction. Intermediate skips do not write the preference. Final Skip and natural completion use the same persisted completion operation.
- The preference is written before the existing local readiness/loading flow begins. A write failure remains on the current stage with an accessible Retry action. Once stored as true, later cold launches bypass the introduction.
- A local-read failure shows a clear message and Retry action. Returning from background does not rerun the startup gate while its ViewModel remains alive.
- The three camera-feed photographs and transparent onion logo are the exact local WebP assets supplied in `design/intro-reference/assets/`. The scan lines, boxes, grades and confidence percentages are decorative prototype placeholders, not actual object analysis. The one-time flag remains excluded from Android backup and device transfer.

---

## 3. Screen Specifications

### 3.1 Home Screen

**Purpose**: Entry point, primary actions.

| Element | Specification |
|---------|---------------|
| App bar | Title "OnionAI", no actions |
| Primary button | "New Inspection" — prominent, full-width |
| Secondary | "History" — navigates to history list |
| Status | Offline indicator (always offline-capable) |
| Footer | Version, policy version loaded |

**States**: Empty (no history), populated (recent inspections preview)

---

### 3.2 New Inspection Screen

**Purpose**: Capture lot metadata before scanning.

| Field | Type | Required | Notes |
|-------|------|----------|-------|
| Lot ID | Text input | Yes | Manual entry or scanned barcode |
| Variety | Dropdown | Yes | Configurable from policy |
| Location | Text / GPS | No | Optional, offline-friendly |
| Procurement Scheme | Dropdown | No | MSP, Market Intervention, Export, etc. |
| Inspector | Text | No | Optional |
| Notes | Multiline text | No | Free text |

**Actions**: "Continue to Scan" (enabled when required fields valid), "Cancel" (back to Home)

**Validation**: Inline errors, no submission until valid

---

### 3.3 Scan Screen

**Purpose**: Camera preview and capture.

| Element | Specification |
|---------|---------------|
| Preview | CameraX PreviewView, full screen |
| Flash control | Icon button: Off / On / Auto / Torch (cycle) |
| Capture button | Large, bottom center, haptic feedback |
| Gallery pick | Secondary icon (optional, for existing photos) |
| Guidance overlay | Semi-transparent: "Position reference object + onions in frame (calibration card improves accuracy)" |
| Reference hint | "Place calibration card next to onions" |
| Error banner | Top snackbar: "Blur detected — hold steady" etc. |

**States**:
- **Ready**: Preview active, capture enabled
- **Capturing**: Brief shutter animation, button disabled
- **Validating**: "Checking image quality..." spinner
- **Error**: Banner with actionable message ("Too dark — enable flash")
- **No Calibration**: Reference object not detected — "Calibration card not found. Measurements will be in pixels only. Tap to retry or continue without calibration."

**Orientation**: Locked to portrait for consistency; EXIF rotation handled in pipeline

---

### 3.4 Analyzing Screen

**Purpose**: Feedback during AI processing.

| Element | Specification |
|---------|---------------|
| Progress | Indeterminate circular progress |
| Status text | "Detecting onions…" → "Measuring defects…" → "Applying grading policy…" |
| Cancel | "Cancel" button (returns to Scan, discards image) |
| Time estimate | Optional: "Usually 3–5 seconds" |

**No technical details** (model name, inference time, etc.) — hidden unless debug build

---

### 3.5 Result Screen

**Purpose**: Show observations, decision, explanation — **separated clearly** (spec §12).

#### Layout Structure

```
┌─────────────────────────────────────┐
│ Result Header                       │
│  Grade: LARGE  (85%)                │
│  Policy: AGMARK_Onion_Grade_A v1.0  │
├─────────────────────────────────────┤
│ OBSERVATIONS                        │
│  ┌───────────────────────────────┐  │
│  │ Sample Count: 12              │  │
│  │ Avg Diameter: 68 mm ± 4 mm    │  │
│  │ Size Range: 52–81 mm          │  │
│  └───────────────────────────────┘  │
│  Visible Defects:                   │
│  ┌───────────────────────────────┐  │
│  │ Sprouts: 2 onions (15% area)  │  │ ⚠ Flag
│  │ Rot: 0 detected               │  │
│  │ Mechanical Damage: 1 (3%)     │  │
│  │ Skin Defects: 3 (8%)          │  │
│  └───────────────────────────────┘  │
├─────────────────────────────────────┤
│ DECISION                            │
│  Grade: Medium (85% compliance)     │
│  ┌───────────────────────────────┐  │
│  │ ✓ Size within Medium range    │  │
│  │ ✓ No rot detected             │  │
│  │ ⚠ Sprouts exceed 10% threshold│  │
│  └───────────────────────────────┘  │
├─────────────────────────────────────┤
│ EXPLANATION & FLAGS                 │
│  ⚠ Manual Review Recommended:       │
│  • Sprout detection confidence 0.62 │
│  • Calibration uncertainty ±4 mm    │
│  [View Full Report] →               │
└─────────────────────────────────────┘
```

#### Visual Rules

| Element | Style |
|---------|-------|
| Grade | Large, color-coded (Green=Pass, Amber=Conditional, Red=Fail) |
| Observations | Neutral, factual, with uncertainty (±) |
| Decision | Derived from policy, not raw model output |
| Flags | Amber icons with "⚠" prefix, tap for detail |
| Explanation | Rule-condition language, not technical |

**Never**: Show "Grade A — 95% confident" when uncertainty flags exist
**Always**: Show "Grade A — Manual review recommended: low sprout confidence"

When `CALIBRATION_MISSING` flag present, diameter shows as "~68 mm (uncalibrated)" with amber warning.

---

### 3.6 Report Screen / Dialog

**Purpose**: Generate and share local report.

| Element | Specification |
|---------|---------------|
| Preview | Scrollable report preview (same structure as Result + metadata) |
| Actions | "Save PDF", "Share", "Done" |
| QR code | Bottom of report: compact payload |
| Filename | `OnionAI_Inspection_<ID>_<date>.pdf` |

**Report Content Order** (per spec §13):
1. Inspection ID, date/time, inspector
2. Lot info (variety, location, scheme)
3. Standard/policy name + version
4. Sample information (count, selection method)
5. Measured attributes table (with uncertainty)
6. Grade/result
7. Uncertainty/manual-review flags
8. Major defect findings
9. Explanation (rule conditions)
10. QR code

---

### 3.7 History Screen

**Purpose**: List past inspections.

| Element | Specification |
|---------|---------------|
| List | Vertical, most recent first |
| Item | Inspection ID, date, variety, grade badge, policy version |
| Tap | Navigate to Result screen (read-only) |
| Long press | Context menu: "Share Report", "Delete" |
| Empty state | "No inspections yet — start a new one" |
| Search/filter | By date range, grade, variety (future enhancement) |

---

## 4. Component Design System

### 4.1 Color Roles (Material 3)

| Role | Usage |
|------|-------|
| Primary | Primary actions (New Inspection, Capture) |
| Secondary | Secondary actions (History, Cancel) |
| Tertiary | Accent highlights (flash toggle) |
| Error | Validation errors, critical flags |
| Error Container | Error banners background |
| Surface | Cards, sheets |
| On Surface | Primary text |
| Outline | Borders, dividers |

**Grade colors** (semantic, not M3 roles):
- Pass/Good: Green (`#2E7D32`)
- Conditional/Review: Amber (`#F57F17`)
- Fail: Red (`#C62828`)

### 4.2 Typography

| Style | Usage |
|-------|-------|
| Display Large | Grade on Result screen |
| Headline Medium | Screen titles |
| Title Large | Section headers (Observations, Decision) |
| Body Large | Primary content, measurements |
| Body Medium | Secondary content, explanations |
| Label Large | Buttons, chip labels |
| Label Small | Captions, metadata (policy version) |

### 4.3 Iconography

- Material Icons (filled) — consistent, accessible
- Custom icons only for domain-specific (onion, sprout, calibration card)

### 4.4 Spacing & Sizing

- 8dp base grid
- Touch targets ≥ 48dp
- Content padding: 16dp (mobile), 24dp (tablet)

---

## 5. Uncertainty & Flag Visual Language

*Authoritative source: Architecture.md §4.1 UncertaintyFlag enum*

| Flag | Icon | Color | Label |
|------|------|-------|-------|
| LOW_CONFIDENCE | ⚠️ | Amber | "Low confidence" |
| NOT_OBSERVABLE | 👁️‍🗨️ | Blue | "Not observable" |
| MANUAL_REVIEW_RECOMMENDED | 📋 | Amber | "Manual review recommended" |
| CALIBRATION_MISSING | 📏 | Amber | "No calibration" |
| OCCLUSION | 🔲 | Amber | "Partial view" |
| SHADOW_INTERFERENCE | 🌑 | Amber | "Shadows detected" |

**Rules**:
- Flags inline with measurements, not hidden in menus
- Tap flag → bottom sheet with plain-language explanation
- Multiple flags aggregate with highest severity color

---

## 6. Accessibility

- All interactive elements: content descriptions
- Color never sole indicator (grade has text + icon + color)
- Dynamic text scaling supported (sp units)
- TalkBack navigation order logical
- High contrast mode respected (M3 default)

---

## 7. Error & Empty States

| Scenario | Message | Action |
|----------|---------|--------|
| Camera permission denied | "Camera access needed to capture onions. Enable in Settings." | "Open Settings" button |
| No reference object | "Calibration card not detected. Place card next to onions." | Retry capture |
| Image too blurry | "Image blurry. Hold steady, ensure good lighting." | Retry capture |
| Model not loaded | "Analysis unavailable. Restart app." | Retry / contact support |
| No inspections | "No inspections yet. Tap 'New Inspection' to start." | — |
| Policy load failed | "Grading policy not found. Using defaults." | Retry / check config |
| No calibration | "Calibration card not detected. Measurements will be approximate (pixels only). Place card and retry, or continue." | "Retry" / "Continue" |

---

## 8. Responsive Considerations

- **Phone (default)**: Single-pane, bottom navigation not needed (4 screens max)
- **Tablet / Foldable**: Two-pane (list + detail) for History, wider Scan preview
- **Landscape**: Scan screen adapts (preview rotates, controls reposition)

---

## 9. Animation & Motion

| Interaction | Animation |
|-------------|-----------|
| Screen transitions | Standard Compose Navigation (slide) |
| Capture shutter | Brief scale + flash (100ms) |
| Progress → Result | Cross-fade (200ms) |
| Flag tap → sheet | Slide up (200ms) |
| Button press | Ripple (M3 default) |

**No gratuitous animations** — respect "reduce motion" setting

---

## 10. Future Extensibility Points (Not Implemented)

| Feature | Design Hook |
|---------|-------------|
| Multi-sample lot inspection | "Add Sample" button on Result screen |
| External sensors | "Add Sensor Data" in New Inspection |
| Admin policy editor | Hidden debug menu → Policy Viewer |
| Multi-language | String resources ready for translation |
| Dark theme | M3 dynamic color + custom dark scheme |

---

## 11. Design Tokens Summary

```kotlin
// Conceptual — defined inline in feature modules initially
// Extract to shared module only when used by 3+ features
object OnionAITokens {
    // Grade colors
    val GradePass = Color(0xFF2E7D32)
    val GradeConditional = Color(0xFFF57F17)
    val GradeFail = Color(0xFFC62828)
    
    // Uncertainty flag colors
    val FlagWarning = Color(0xFFF57F17)
    val FlagInfo = Color(0xFF1976D2)
    val FlagCritical = Color(0xFFC62828)
    
    // Measurement uncertainty display
    val UncertaintyFormat = "±%.1f mm"
    val ConfidenceFormat = "%.0f%%"
}
```

---

## 12. What This Design Explicitly Avoids

- Dashboards with charts/graphs
- Technical AI settings (confidence sliders, model selection)
- Login / account screens
- Sensor configuration panels
- Cloud sync indicators
- Debug overlays in release builds
- Marketing copy; the technical, one-time OnionAI introduction is staged separately from the inspection workflow
- Premature design token modules (`core/design`)
