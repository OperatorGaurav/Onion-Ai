# OnionAI — Memory.md

### Startup preference foundation (2026-10-20)
- Added an application-scoped Preferences DataStore abstraction using the single file `onionai_startup_preferences` and Boolean key `intro_completed`. A missing key reads as `false`; marking completion is a suspendable, idempotent write and the exposed Flow suppresses identical values.
- The preference remains UI-independent. Its file is excluded by exact path from cloud backup and device transfer; inspection records and images retain their existing backup eligibility.

### Startup gate and Android splash (2026-10-20)
- MainActivity installs AndroidX SplashScreen before `super.onCreate()` and transitions from a static onion mark on a dark-green background into the matching Compose surface.
- `StartupViewModel` reads the intro preference and waits for Room's first successful inspection-summary emission. Home receives that initial list so an empty history is not shown before Room's initial value is known. Startup errors offer Retry; cancellation is not converted to an error.
- The root startup branch composes `AppNavHost` once readiness succeeds and stays ready across ordinary foreground transitions. A process recreation repeats startup reads; navigation restoration depends on existing Compose saved state.
- A false preference selects the one-time introduction before Room readiness; a true preference goes directly to the existing startup loader/readiness path.

### One-time startup introduction (2026-10-20)
- `IntroductionTimeline` is a shared 6-second clock: feed 1 at 0.3–1.8 s, feed 2 at 1.8–3.2 s, feed 3 at 3.2–4.6 s, then brand reveal through 6.0 s.
- The reference WebP assets are byte-identical to the packaged resources: three feeds and the transparent logo. Center-cropped stills receive 1.0→1.07 Ken Burns scaling, 350 ms crossfades, and `FilterQuality.High`. Vignette and scan overlays remain layered without blurring the photo. The prototype labels and scores are illustrative only.
- One **Skip** button advances one stage; only final-stage Skip completes. Automatic and final Skip share the guarded DataStore write; failure remains retryable. Room readiness starts only after the completion write succeeds.
- Timeline advancement pauses while lifecycle state is not STARTED. Its elapsed time is saveable across configuration changes and resumes at the same point after foreground return; process death before completion can restart at feed one. A persisted `intro_completed = true` bypasses the intro and enters the loader/readiness path. Force-stop/relaunch retains app data; clearing app storage or uninstalling can reset the preference and replay is expected.

### Persistent inspection milestone (2026-10-11)
- Added a version-1 Room/SQLite database with inspection and capture records linked by a foreign key. Counts are queried from capture rows; app-private image files remain separate and are not deleted by database operations.
- Home creates an inspection before opening Scan; capture metadata is persisted before the UI reports success. History displays persisted sessions, an honest empty state, and opens the saved session for image review. No grading or persistence-backed sample data is presented.
- Database close/reopen and image readability, empty/persisted History, and navigation/capture persistence tests are in place; lifecycle milestone below records the latest connected-device verification.

### Inspection lifecycle milestone (2026-10-12)
- Inspection status remains in the existing version-1 Room column; no schema migration was required. `IN_PROGRESS` inspections can transition once to `COMPLETED` or `ABANDONED`.
- Scan exposes Finish Inspection and confirmation-gated Abandon Inspection actions. Room status changes complete before navigation; failures retain an error and do not report success. Completed and abandoned inspections open as read-only image review, and Room rejects new capture metadata unless the inspection remains in progress.
- Home and History show saved status. Unit, Room close/reopen, and API 37 Compose tests cover status transitions, cancellation, capture gating, and review of retained images.

### Image-quality foundation milestone (2026-10-11)
- Scan image review can calculate preliminary offline RGB metrics from saved files using bounded downsampling: encoded dimensions, mean linear-light luminance, luminance standard deviation, and Laplacian variance.
- These are measurements only. Acceptance thresholds remain TBD until benchmark results are available; onion detection, count, occlusion, and framing remain unassessed without a validated detector.

## Runtime Project State

### Current Phase: 1 (Android Foundation) — **COMPLETE**
### Last Updated: 2026-09-10

### Completed in Phase 1
- [x] Dependencies: navigation-compose, lifecycle-viewmodel-compose
- [x] Package structure created
- [x] Navigation graph: Home → Scan → Result → History
- [x] HomeScreen + HomeViewModel
- [x] ScanPlaceholderScreen + ScanViewModel
- [x] ResultPlaceholderScreen + ResultViewModel
- [x] HistoryScreen + HistoryViewModel (with in-memory mock data)
- [x] CameraController interface (stub)
- [x] InferenceEngine interface (stub)
- [x] OnionAIApplication
- [x] Theme: OnionAI brand colors, typography
- [x] Unit tests: ViewModels (2 tests passing)
- [x] UI tests: Navigation, HomeScreen (compilation verified, execution requires device)
- [x] Cleanup: Mock data moved to ViewModel, GradeBadge uses semantic grade colors, unused colors.xml removed

### Active Decisions
- Single app module (package-based)
- Manual constructor injection via AppModule
- No Hilt, no Room, no CameraX, no AI runtime
- CameraController & InferenceEngine are interface stubs only
- Mock inspection data in HistoryViewModel (replaces Room in Phase 4)
- GradeBadge uses semantic GradePass/Conditional/Fail colors from design system
- @file:OptIn(ExperimentalMaterial3Api::class) for Material 3 experimental APIs

### Next Phase Target: Phase 2 (Simple Inspection UI)
- New Inspection screen with lot metadata
- Dummy data repository (in-memory)
- End-to-end placeholder flow

### Known Blockers / Open Questions
- None

### Phase 1 Cleanup Summary (2026-09-10)
- Moved `MockInspection` data class and `mockInspections` list from `HistoryScreen` Composable to `HistoryViewModel` as `Inspection` data class and `mutableStateOf` property
- Updated `GradeBadge` in `HistoryScreen` to use semantic `GradePass` (LARGE), `GradeConditional` (MEDIUM), `GradeFail` (SMALL) colors instead of generic Material primary/secondary/tertiary
- Removed unused `res/values/colors.xml` (legacy Material colors not used by Compose theme)
- Kept `res/values/themes.xml` (referenced in AndroidManifest.xml for base Activity theme)
- Added `@file:OptIn(ExperimentalMaterial3Api::class)` to 4 Composable files using TopAppBar
- Fixed NavigationTest imports and button text for Compose test compatibility
