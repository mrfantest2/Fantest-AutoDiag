# CP022 Light and Dark appearance acceptance
Date: 2026-10-29, Asia/Dubai. Production HOLD. Existing draft PR #1 retained.
Source commit: c92d9a626d3fa8f6a692bd2600b9223dde62ae07.
Local branch: feature/cp020-safe-diagnostics; PR branch: feature/adaptive-workspace.

## Delivered
Saved Dark / Light / Follow system selection, Dark by default. Garage gear > Appearance and full Scanner Settings expose the preference; the old scanner day/night menu opens the same selector.
Shared palette covers Garage, Scanner, offline CAN and Signal Finder, recorded diagnostics, Bluetooth and USB screens, list rows and chart decoration. Native dialogs, action bar, status/navigation icons follow the selected appearance. Vehicle artwork and user trace colors are preserved.
During connected, connecting or simulated Scanner sessions, explicit theme changes are saved but recreation is deferred to avoid stopping transport. Scanner handles uiMode without framework recreation and defers a requested palette while active. Physical live-session system-night changes remain unverified.

## Verification
- New palette tests first failed compilation because ThemePalette did not yet exist.
- Fresh full forced JVM run: 237 tests (124 Android + 113 library), 0 failures/errors/skips. Subsequent final-source Android suite reran after changes; library unchanged from the forced run.
- Final build: testDebugUnitTest, :library:test, assembleDebug and assembleDebugAndroidTest PASS.
- Final S25 instrumentation: 11 tests, zero failures/skips: 3 appearance tests + 8 safety/transport tests. Actual chooser switching, preference persistence across recreation, Light offline/Bluetooth/Scanner screens and same-activity preservation of simulation during a theme change passed.
- Initial device run: 10 passed, 1 failed because the test matched Android's uppercase Start simulation button case-sensitively. Isolated retry reproduced it. Case-insensitive matching fixed the test; final full 11-test run passed.
- Screenshots reviewed: Garage Light/Dark and Scanner Light. Final screenshots retained privately under CP020-deliverables/cp022-final-screens on MASTER-PC.
- Reviewer found session recreation hazard; fixed and verified by simulation regression. Dead preference-loop checks removed.
- Final lint task executes with abortOnError=false, but is NOT clean: 173 MissingTranslation errors and 146 warnings. Previous debt: 169 translation errors and 140 warnings. Four new appearance strings have Arabic translations and default English; other locales fall back to English. No API-level lint errors remain.
- Deck offline through MASTER-PC Tailscale: deployment/tablet acceptance BLOCKED.
- TOPDON command/capability guards preserved. No diagnostic commands sent to TOPDON.

## QA APK and S25
Package: win.fantest.autodiag.
Version: 0.9.9-cp022-appearance, code 22, minSdk 26, targetSdk 36.
APK: C:\Projects\CP020-deliverables\Fantest-AutoDiag-0.9.9-cp022-qa.apk.
SHA-256: 1A2FD4DB51B5BDAB6E133B1F406972BD7E727376B2B1C3761025763EA42247DC.
Signing certificate SHA-256: a3c5765d65e8a763a0c165c78e7a9bfad17f389275680fab086b02d3999434ca.
Signature verification PASS; same certificate as installed code21.
S25 verified SM-S938B at 100.99.16.99:5555. Compatible install -r Success. Installed base.apk hash equals the artifact. First install date preserved: 2026-10-23 20:47:32. Final update: 2026-10-29 14:17:26. Garage launch PASS.
No uninstall/data clearing. Profiles, saved files and pairings preserved. Tests restored the original appearance preference.

## Exact changed source files

- androbd/build.gradle
- androbd/src/androidTest/java/com/fr3ts0n/ecu/gui/androbd/AppearanceDeviceTest.java
- androbd/src/main/AndroidManifest.xml
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/Appearance.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/BluetoothConnectionActivity.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/BtDeviceListActivity.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/CanWorkspaceActivity.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/ChartActivity.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/DashBoardActivity.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/GarageActivity.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/MainActivity.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/PidCustomization.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/RecordedDiagnosticsActivity.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/ScannerSurface.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/SettingsActivity.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/ThemePalette.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/UsbDeviceListActivity.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/WorkspaceGraphics.java
- androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/usb/UsbDiagnosticsActivity.java
- androbd/src/main/res/drawable/scanner_row_background_light.xml
- androbd/src/main/res/layout/dashboard.xml
- androbd/src/main/res/layout/obd_item.xml
- androbd/src/main/res/layout/obd_list.xml
- androbd/src/main/res/values-ar/appearance.xml
- androbd/src/main/res/values/appearance.xml
- androbd/src/main/res/values/styles.xml
- androbd/src/main/res/xml/settings.xml
- androbd/src/test/java/com/fr3ts0n/ecu/gui/androbd/ThemePaletteTest.java
- docs/superpowers/plans/2026-10-29-appearance.md
- docs/superpowers/specs/2026-10-29-appearance-design.md

Remaining: Deck acceptance, physical active-session theme changes, broader accessibility/landscape coverage and release debt. Production HOLD; no merge/publication.
