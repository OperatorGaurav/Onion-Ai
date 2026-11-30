# OnionAI Project Preview Guide

This guide describes the current Compose Preview entry points and where the app's behavior lives. Preview sample records and the fake scan repository are confined to `@Preview` functions; production navigation continues to use the regular screens and Room repository.

## Open and refresh Compose Preview

1. Open the project in Android Studio and let Gradle sync finish.
2. Open a screen file listed below, then choose **Code > Split** or use the **Preview** tool window. The editor gutter may also offer **Show Preview** beside each `@Preview` function.
3. Click **Refresh** in the Preview pane after source changes. If Android Studio reports stale or missing previews, run **Build > Make Project**, then refresh.
4. Select a named preview from the Preview pane to inspect the state or device size it represents.

Previews use fixed sample values and no live Room data. The scan preview uses an in-memory repository and a camera-surface placeholder. The startup intro previews use fixed points on the existing animation clock; auto-advance is disabled only for those preview compositions.

## Preview inventory

| Feature | File | Preview states |
|---|---|---|
| Home | `app/src/main/java/com/onionai/app/feature/home/HomeScreen.kt` | Normal, empty day, preview metrics, resume available, compact phone |
| Scan | `app/src/main/java/com/onionai/app/feature/scan/ScanPreviews.kt` | Active inspection with camera placeholder, completed read-only inspection with a saved-capture row |
| History | `app/src/main/java/com/onionai/app/feature/history/HistoryScreen.kt` | Empty, populated with active/completed/abandoned records |
| Result | `app/src/main/java/com/onionai/app/feature/result/ResultPlaceholderScreen.kt` | Placeholder result in light and dark themes |
| Startup animation | `app/src/main/java/com/onionai/app/feature/startup/StartupIntroduction.kt` | Real-onion scan, second feed, third feed, brand reveal |
| Startup readiness | `app/src/main/java/com/onionai/app/feature/startup/StartupScreens.kt` | Loading, retryable error |

These previews call the production screen Composables. Small private content functions are used where a screen normally reads a ViewModel, so preview data can be supplied without constructing the app graph.

## What needs a device or emulator

Compose Preview does not run app navigation, DataStore startup coordination, Room persistence, or Android permission dialogs. It also cannot show a live CameraX feed or capture a real image. Use an emulator or physical Android device for those behaviors. The Scan preview displays the real Scan screen around a preview-only camera placeholder; it does not bind CameraX.

The Result destination is explicitly a placeholder: its current sample grade and measurements are illustrative UI content, not output from inference or a grading policy. Image review requires a real saved image to validate decoding and image-quality calculations.

Home includes **Replay first-launch animation**. It replays the existing intro for the current session and returns to Home after completion. It does not clear inspection records, captured images, or the saved first-launch preference.

## Add a preview for a new screen

Prefer a preview of the production screen Composable. If the screen is coupled to a ViewModel or repository, keep a small stateless content Composable that accepts the state the UI already renders, then have both the production wrapper and preview call it. Put fixed preview-only records next to the preview, wrap it in `OnionAITheme(dynamicColor = false)`, and use descriptive names. For camera-backed screens, pass a preview-only surface in place of camera binding. Do not add sample records to repositories used by the running app.

## Project map

### App entry, dependency wiring, and navigation

- `app/src/main/java/com/onionai/app/MainActivity.kt` installs the Compose theme and startup root.
- `app/src/main/java/com/onionai/app/OnionAIApplication.kt` owns the application-scoped manual `AppModule`.
- `app/src/main/java/com/onionai/app/di/AppModule.kt` constructs DataStore, Room, repositories, and ViewModel factories.
- `app/src/main/java/com/onionai/app/navigation/OnionAIDestinations.kt` defines route names and route arguments.
- `app/src/main/java/com/onionai/app/navigation/AppNavHost.kt` connects Home, Scan, Result, and History destinations.

### Startup

- `feature/startup/StartupRoot.kt` connects startup state to the app navigation host.
- `feature/startup/StartupViewModel.kt` selects intro/readiness/error states and handles retry/completion.
- `feature/startup/StartupPreferences.kt` stores the first-launch preference in DataStore.
- `feature/startup/StartupIntroduction.kt`, `IntroductionStage.kt`, and `IntroductionTimeline.kt` render and time the intro animation.
- `feature/startup/StartupScreens.kt` contains local loading and retryable error UI.

### Inspection screens and state

- `feature/home/HomeScreen.kt` and `HomeViewModel.kt` start inspections and show recent sessions.
- `feature/scan/ScanPlaceholderScreen.kt` owns camera permission, CameraX preview/capture, lifecycle actions, saved-image review, and image-quality display.
- `feature/scan/ScanViewModel.kt` coordinates capture persistence and the in-progress/completed/abandoned lifecycle.
- `feature/scan/ScanImageFiles.kt` reads image metadata and decodes saved captures.
- `feature/scan/ScanImageQuality.kt` computes preliminary, uncalibrated RGB image metrics; it does not accept/reject images.
- `feature/history/HistoryScreen.kt` displays the saved inspection list; `HistoryViewModel.kt` exposes its repository Flow.
- `feature/result/ResultPlaceholderScreen.kt` and `ResultViewModel.kt` are the current result placeholder; model inference and policy grading are not integrated.

Home uses the approved artwork in `design/references/home-approved-reference.png.png` as its visual source, with the logo, onion pair, and farm scene packaged as separate drawable assets. It shows exactly four bottom destinations: Home, Reports, Guide & Help, and Settings. Reports links to the existing inspection History; grading reports are not implemented. Guide & Help and Settings are placeholders. The Home dashboard counts completed inspections whose `createdAtMillis` falls on the device's current local date and labels that start-date basis explicitly. The Room schema has no completion timestamp or weight measurement, so weight is shown as unavailable.

### Data, camera, inference, and theme

- `core/database/InspectionDatabase.kt` defines Room inspection/capture records, their relationship, DAO queries, and schema version.
- `core/database/InspectionRepository.kt` implements the repository boundary over Room.
- `core/database/InspectionRecordMapper.kt` maps persisted captures to scan UI records.
- `core/camera/CameraController.kt` is an interface contract; current Scan UI binds CameraX directly.
- `core/ml/InferenceEngine.kt` is the runtime-neutral inference contract and output metadata; no runtime implementation is wired yet.
- `ui/theme/Color.kt`, `Type.kt`, and `Theme.kt` define app colors, typography, and Material 3 composition.

### High-level screen flow

```mermaid
flowchart TD
    A[MainActivity] --> B[StartupRoot]
    B --> C{Startup state}
    C -->|First launch| D[Introduction animation]
    C -->|Loading or error| E[Startup readiness UI]
    C -->|Ready| F[AppNavHost]
    D -->|Complete or skip| E
    F --> G[Home]
    G --> H[Scan inspection]
    G --> I[History]
    G -->|Replay animation| D
    I --> H
    F --> J[Result placeholder]
    H -->|Capture saved locally| K[Room inspection/capture records]
    K --> G
    K --> I
```

## Tests and non-visual code

Use Android Studio's test gutter actions or Gradle tasks. Unit tests run with `:app:testDebugUnitTest`; instrumentation tests need a running emulator/device and run with `:app:connectedDebugAndroidTest`.

Existing tests cover startup preference and state transitions, introduction timeline math, Home/History/Scan ViewModels, Room persistence, navigation, screen content, image orientation, image-quality calculations, capture recovery, and inspection lifecycle. Relevant files are under `app/src/test` and `app/src/androidTest`.

Repositories, Room entities/DAO, camera contracts, image processing, startup coordination, navigation, and theme infrastructure do not have meaningful standalone visual previews. Their responsibilities and boundaries are mapped above; behavior is exercised by the tests listed here where a test exists. `StartupRoot`, `AppNavHost`, and `MainActivity` are integration/composition roots and are intentionally tested or run as app flows instead of embedded in Preview, since they initialize Android app/navigation state.

## Compose Preview limitations

- Preview renders a fixed composition, not the animation over time. The intro previews choose representative fixed timestamps; run the app to see the complete motion.
- Activity result launchers, camera hardware, file capture, lifecycle transitions, DataStore, Room, and actual navigation require a device/emulator or focused tests.
- Preview rendering can differ from a device in system bars, fonts, screen cutouts, camera characteristics, and Android Studio tooling support.
- Preview compilation is included in the normal Kotlin source compile, but successful `assembleDebug` does not prove that Android Studio's design renderer can render every preview. Inspect the Preview pane for final visual confirmation.
