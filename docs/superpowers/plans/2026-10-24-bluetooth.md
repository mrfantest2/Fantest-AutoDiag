# Bluetooth Implementation Plan
> For agentic workers: use superpowers:executing-plans for inline implementation.
Goal: explicit Bluetooth Classic/BLE alongside USB.
Architecture: retain native transports, add connection activity and explicit transient MainActivity medium selection.
Tech Stack: Java AndroidSDK36/min26, existing Gradle/JUnit4.
Spec: docs/superpowers/specs/2026-10-24-bluetooth-design.md
## Global Constraints
Deck only. Preserve prefs/pairing/signing. No writes, no automatic connections on screen open. No new dependencies.
## Review Focus
Absent adapter, permission denial, old Android permissions, BLE scanner null, saved auto-reconnect overriding explicit choice.
## Task1: Connection and picker hardening
Files: BluetoothConnectionActivity.java, BluetoothLaunch.java, MainActivity.java, GarageActivity.java, BtDeviceListActivity.java, BleDeviceListActivity.java, AndroidManifest.xml, build.gradle; test BluetoothLaunchTest.java.
- [ ] Test explicit Classic/BLE routing and reject USB/invalid/null overrides; watch fail before adding helper.
- [ ] Add Bluetooth screen with permission/status/settings and two scanner choices; no radio toggling on open; transient transport extra. Main disables saved auto-reconnect for explicit selection. Remove exit radio disable.
- [ ] Guard picker callbacks, null radio/scanner and permissions including legacy location. Show empty/error state.
- [ ] Commit/push and build exact published clean SHA on MASTER; run124existing+new tests and APK signature check.
- [ ] Deploy update Deck only. Test new screen, permission flow, settings/return, both pickers, USB regression and native screenshot. No hardware communication until adapter chosen.
- [ ] Document verified results/limitations and save APK/full source in Deck Downloads; independent code review; keep PR draft.
