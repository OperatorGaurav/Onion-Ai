# Phase 1 Verification Recovery and Test Safety

Status: verification in progress; Phase 1 is **not fully verified**. The existing AVD `OnionAI_Pixel7a_API37` must remain outside destructive test runs.

## Instrumentation run findings

The historical result file is `app/build/outputs/androidTest-results/connected/debug/TEST-OnionAI_Pixel7a_API37(AVD) - 17.xml`. It reports eight tests and three failures; it does not report a suite-level process crash:

1. `HomeScreenTest.homeShowsDashboardAndInspectionAction` expects `Guide & Help`, while the current UI exposes the localized Guide label.
2. `NavigationTest.testHistoryBackToHome` cannot find the expected `Open inspection history` text in Reports.
3. `NavigationTest.testScanCapturesMultiplePrivateImagesWithoutAnalyzing` has an empty failure element and no recorded exception.

The third failure is not diagnosable from its XML alone. The device log shows that this test was still running when a second manual `am instrument` command was started against the same test package. That overlap is a likely explanation for the empty failure, but the saved output does not prove causation. The separately launched manual runner returned `shortMsg=Process crashed`; it ran concurrently with Gradle's runner and is not evidence that Gradle's entire test suite process crashed.

The Gradle daemon log records the actual teardown:

```text
Uninstalling com.onionai.app from device emulator-5554.
Uninstalling com.onionai.app.test from device emulator-5554.
```

No project Gradle file, script, test runner argument, or external project script sets this option. The project uses AGP **9.4.1** and the AGP built-in Android test engine. AGP passes `android-test.uninstall-after-tests=true`; its source maps that value to the inverse of `android.injected.androidTest.leaveApksInstalledAfterRun`. That option defaults to `false`, so uninstall-after-tests is enabled by default. The test runner did not issue the uninstall; AGP performed it in its test-engine teardown.

## Existing AVD and recovery artifacts

Read-only inspection found:

- AVD config at `D:\AndroidDev\Emulator\OnionAI_Pixel7a_API37.avd\config.ini`, identifying a Pixel 7a hardware profile, API 37.1, x86_64, Google Play system image, virtual back camera, and 10 GB data partition.
- One emulator snapshot named `default_boot` under `D:\AndroidDev\Emulator\OnionAI_Pixel7a_API37.avd\snapshots`. Its metadata references `userdata-qemu.img`. Snapshot metadata is timestamped Nov 3; the stored RAM image is timestamped Oct 22, and its screenshot is timestamped Nov 2. These mixed timestamps do not establish which app data the snapshot contains.
- The emulator process currently holds the userdata qcow2 file open, so read-only `qemu-img info` could not inspect the disk chain. No attempt was made to stop the emulator, restore the snapshot, copy a live disk, or boot/alter the AVD.
- The manifest sets `allowBackup="true"`; backup rules exclude the startup DataStore file but do not exclude the Room database or capture files. This only makes those files eligible for Android backup. No actual cloud/device backup artifact was found locally, and cloud backup state was not checked.

**Recovery conclusion:** a real Quick Boot snapshot artifact exists, but its contents and relation to the pre-test app data are unverified. No app-data backup has been confirmed. Recovery is therefore **unknown and unproven**; do not reinstall, restore, or write to the existing AVD as part of this investigation.

## Safe instrumentation configuration (proposed, not applied)

Use an AGP Gradle Managed Device dedicated to tests. It gets its own managed emulator lifecycle and avoids selecting the existing development AVD. Add this to `app/build.gradle.kts` only after approval:

```kotlin
android {
    testOptions {
        managedDevices {
            localDevices {
                create("onionAiPixel7aApi37Test") {
                    device = "Pixel 7a"
                    apiLevel = 37
                    systemImageSource = "google"
                }
            }
        }
    }
}
```

Build and unit-test without any device:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

Run instrumentation only on the separately managed disposable device:

```powershell
.\gradlew.bat :app:onionAiPixel7aApi37TestDebugAndroidTest `
  -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
```

The leave-installed option is defense in depth; it does not protect app data from tests that clear, seed, or mutate it. The managed test device is disposable and must contain no user records. Do not invoke `connectedDebugAndroidTest` while the development AVD is available as a connected device. Do not start an overlapping `am instrument` command while Gradle instrumentation is running. Capture the Gradle exit code and XML/HTML report before any follow-up command.

The separate managed device was configured and used in a single Gradle invocation. The generated task was `:app:onionAiPixel7aApi37TestDebugAndroidTest`. AGP provisioned the `onionAiPixel7aApi37Test` Pixel 7a, API 37, Google APIs x86_64 managed device. This is separate from the existing AVD and is disposable. The task completed test execution and reported 33 tests: 22 passed and 11 failed. XML and per-test logcat are under `app/build/outputs/androidTest-results/managedDevice/debug/onionAiPixel7aApi37Test/`.

Build verification performed before instrumentation:

- `:app:assembleDebug` — passed.
- `:app:testDebugUnitTest` — passed.
- `:app:compileDebugAndroidTestKotlin` — passed.
- `:app:onionAiPixel7aApi37TestDebugAndroidTest` — failed: 22 passed, 11 failed.

The 11 managed-device failures and their observed causes are:

- `CameraLocaleRecreationTest.changingLanguageDuringScanRecreatesActivityAndRestoresCameraAndInspection`: test failed at line 51 because it searched for “Start a new inspection”; the actual Home action is “Start New Inspection”. It never entered Scan, so CameraX recreation is **not verified**.
- `NavigationTest.testScanCapturesMultiplePrivateImagesWithoutAnalyzing`: Espresso could not obtain window focus within 10 seconds. The report does not establish a production defect or a more specific cause.
- Two `InspectionLifecycleTest` cases: production threw `Resources$NotFoundException` at `ScanPlaceholderScreen.kt:258`, where `getString(R.plurals.scan_saved_capture_count, …)` is used instead of quantity-aware plural lookup. This is a real defect and remains unfixed in this verification change.
- `ScanCaptureRecoveryTest.failedCaptureShowsErrorKeepsSessionAndAllowsSuccessfulRetry`: assertion expects “Capture 2 saved on this device.”, but the UI uses the localized `scan_capture_saved` message “Capture saved on this device.” The expected text is stale.
- Six `StartupContentTest` cases: assertions use English text/content descriptions (`Skip`, `OnionAI`, and “Loading local inspection data”) and exact intro labels that do not match the current resource-backed semantics; the timeline case also asserts a stage condition that was not true at its checked point. These failures need test setup/semantics review before being used to judge production behavior. No startup timing or replay behavior was changed.

No tests were weakened or suppressed. No rerun was started after this report. A future rerun should first correct the confirmed wrong assertions and plural-resource defect, then rerun the same single managed-device Gradle task. Do not run `connectedDebugAndroidTest` against the development AVD.

The original connected run’s `Process crashed` message belonged to the separately launched manual `am instrument` process, which overlapped Gradle’s connected runner. The Gradle result itself recorded the three test failures listed above; it did not prove that the Gradle suite process crashed. The overlap is directly recorded in the retained device logs and is the explanation for the manual process crash, not a proven cause of the third test’s empty failure.

## Dark-mode and contrast audit (source inspection only)

- `OnionAITheme` follows system dark mode and selects Android dynamic Material 3 colors on API 31+, with custom light/dark fallback schemes below that.
- `MainActivity` now wraps the app root in a Material 3 `Surface` using theme background and on-background colors. This addresses the previously observed black default text on a dark window where a screen had no content-color provider.
- Home and Reports use fixed cream/white/forest/ink colors to retain the approved light palette. They do not switch to a dark palette. Some Material controls and dialogs still draw from the system/dynamic Material scheme, so their contrast and visual fit against those fixed light surfaces needs device review in dark mode.
- History, Result, and most Scan content read Material color-scheme roles; the camera preview and startup introduction use intentional fixed dark surfaces. The language picker also follows Material color roles.
- This source review cannot certify contrast ratios, Hindi glyph rendering, dialog appearance, icon contrast, or clipping in both system modes. Do not treat the previous light-mode Home screenshot as dark-mode verification.

## Remaining localization and layout checklist

For each screen below, repeat in **English and Hindi**, in both system light and dark modes. Inspect a screenshot and the accessibility tree; check small and larger font scales, long Hindi lines, status/navigation bars, scroll reachability, date/number formatting, and no clipped or overlapping text.

| Screen | Content to inspect |
| --- | --- |
| Home | Header descriptions, greeting, dashboard, numbers/weight, inspection chooser, resume/new actions, navigation, notifications/profile messages, replay control |
| Scan | Permission rationale and settings redirect, live/loading/error/retry camera states, flash, capture/count, review image and quality metrics, abandon/complete dialogs, validation and storage errors |
| History | Empty/populated states, inspection IDs/statuses, localized timestamps and capture counts, back/open accessibility labels |
| Result | All grade/decision/observation rows, measurement units, uncertainty, warnings, explanatory/placeholder text and report navigation |
| Reports | Empty/search/no-match, filters, selection/delete dialogs, edit validation, preview/pagination, report metadata, dates, export/share errors and PDF rendering |
| Startup introduction | Every animation phase and overlay, labels/descriptions, skip, saving/completion/error/retry states, Hindi typography during the full timeline |
| Settings and language picker | Selected language indicator, English/Hindi names, title/instructions, back and selection accessibility labels |
| Shared dialogs and errors | Camera permission, abandon, delete, report edit validation, file picker/export errors, loading/error states, focus order and TalkBack descriptions |

Hindi review notes from resource inspection:

- Most checked strings use clear technical terms such as `निरीक्षण`, `व्यास`, `यांत्रिक क्षति`, `कैमरे की अनुमति`, and `सड़न`.
- `intro_tagline` (“स्कैन करें। ग्रेड दें। दोष पहचानें।” ) is understandable but “ग्रेड दें” is somewhat Hinglish/unnatural for a Hindi-only instruction. Consider a Hindi reviewer’s preference for “श्रेणी तय करें” or “ग्रेड निर्धारित करें” before changing it.
- Strings mentioning specific sample grades, stage numbers, or illustrative AI output are product/placeholder wording. Confirm they are accurate and intentionally visible wherever Result is reachable.
- XML key parity does not verify naturalness or layout. No comprehensive native-speaker review or two-language typography pass is complete.

## CameraX lifecycle procedure (future disposable AVD only)

1. On the disposable test device, create or open an in-progress inspection and record its ID, capture count, and capture file names/checksums. Keep camera permission granted.
2. Navigate into Scan and wait for the live preview readiness state; record Activity identity/creation and CameraX bind/unbind evidence through test instrumentation/logs.
3. Change language using the app's language picker while Scan is on the back stack/current route through an approved test hook that calls `AppCompatDelegate.setApplicationLocales`. Do not clear app storage.
4. Assert the Activity is recreated, the same scan route argument and inspection ID are present, and capture rows/files are unchanged. Assert the permission remains granted.
5. Assert the old preview owner is disposed/unbound, the new Activity binds preview + image capture to its lifecycle, and the preview readiness state returns.
6. Capture a new image. Verify the new JPEG decodes and the Room capture row references the same inspection ID; verify older captures remain present and readable.
7. Repeat Hindi→English, then force-stop/restart only the disposable AVD and verify the locale and inspection/capture data. Keep all generated test data confined to that disposable device.

The current nav graph exposes the language picker from Home/Reports navigation, while Scan itself is full-screen. The test should therefore preserve Scan as the current destination using a test-only navigation/language trigger or a controlled locale callback; it must assert this path instead of assuming the picker is reachable from Scan.

## Scope and change record

For the managed-device verification follow-up, the source changes already made and backed up are listed in `backups/phase1-complete-verification-20261104/`: `app/build.gradle.kts`, `HomeScreen.kt`, `ReportsScreen.kt`, `HomeScreenTest.kt`, `NavigationTest.kt`, and this document. The new `CameraLocaleRecreationTest.kt` was newly created and therefore had no pre-existing file to back up. The managed-device run installed test builds and generated isolated test data only on the disposable managed AVD. No commands in this follow-up targeted, booted, installed on, uninstalled from, cleared, or modified the existing development AVD or its files. Existing backup folders were preserved.

The managed-device test artifact directory includes XML and logcat files but no captured screenshot artifacts. Therefore no comprehensive visual inspection in both languages/themes is claimed. Dark-mode status remains **source-inspected, visually unverified**; the dark scheme, fixed cream Home/Reports surfaces, Material dialogs/controls, icons and contrast need screenshot review on the disposable device. The original development AVD snapshot exists, but its app data is not verified; no usable Auto Backup was found locally. Recovery remains unknown and unproven.
