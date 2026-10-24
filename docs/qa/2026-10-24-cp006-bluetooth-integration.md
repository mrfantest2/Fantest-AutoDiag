# CP006 — Bluetooth integration and scanner UI

Date: 24 October 2026 (Asia/Dubai). Target: Steam Deck / BlissOS Android 13 only.
Package: `win.fantest.autodiag`; engineering preview `0.6.0-cp006-bluetooth`, versionCode 7.
Baseline scanner-safety code: `dda5cfcfdf7a1ca4eb35f12929108d2272680f4d`.
PR #1 remains draft. Main and the previous artifact archives are retained.

## Implementation

- Classic: previously bonded devices and nearby inquiry, name/address/transport/selection state, Android system pairing via createBond, bounded inquiry and socket connect timeouts, two bounded retries, cancellation, disconnect, fresh identity after user-driven reconnection.
- BLE: bounded 20-second discovery; name/address/RSSI and advertised serial-service hints; GATT connection, supported service/characteristic matching, notification or indication subscription, property-based write mode, timeout/failure cleanup and manual reconnection.
- Implemented GATT serial profile mappings: Nordic UART, FFE0/FFE1, VLink 18F0, Nexas FFF0, Microchip transparent UART and TIO. These are code mappings, **not physically verified adapter compatibility**.
- An outbound writer guard permits adapter identification first, then a defined adapter-configuration whitelist and read-only standard OBD services 01, 02, 03, 05, 06, 07, 09 and 0A. Clearing (04), control (08), proprietary coding/security/reset/write services and injected multiline payloads are blocked on Bluetooth.
- Both transports require a self-reported ELM327/STN identity before passing diagnostic requests. Identity identifies the claimed command dialect; it does not certify hardware quality or vehicle support.
- DTC clearing and actuator/control actions are hidden and blocked in the scanner. Manufacturer coding/flashing are unavailable.
- Bare legacy scanner launches remain offline. Workspace Bluetooth choices always ask for the adapter instead of silently restoring an address. Preferences and pairing storage are preserved.
- Garage distinguishes USB enumeration from Bluetooth radio state and a diagnostic session. The offline scanner now has a diagnostic empty state and Connection/Garage actions instead of the oversized upstream logo. Simulated, saved-file and retained offline readings have explicit provenance labels.
- BLE RSSI redraws are coalesced to at most two refreshes per second for existing rows. New devices are still shown immediately.

## Faults found and addressed during validation

1. Windows UTF-8 BOM introduced during an edit prevented javac compilation; removed without changing semantics.
2. An unknown bare prompt was stripped before the identity rejection check; corrected.
3. Compact ELM/STN replies produced by StreamHandler could not match spaced identity patterns; corrected and regression-tested.
4. Classic's protocol writer bypassed identity tracking; added the shared outbound guard.
5. BLE incorrectly entered a terminal state after successful serial-profile setup; active I/O and disconnect callbacks now remain enabled.
6. Classic discovery/bond broadcasts were registered as not exported. Android Bluetooth runs in a privileged separate UID, so the receiver now receives only its defined protected system actions with RECEIVER_EXPORTED. The prior 0-device/indefinite-search symptom changed to actual completed discovery.
7. BLE inherited Classic pairing text/actions; BLE now selects GATT directly, with system pairing when required by the peripheral.
8. Cancelled Classic attempts and old workers could affect newer sessions; cancellation and current-worker checks prevent stale callbacks from reviving/stopping the replacement session.
9. A direct legacy Activity launch started simulation implicitly; it now stays offline until an explicit connection action.
10. Initial device QA launched a private Activity directly and bypassed the normal workspace launch contract. The reproducible harness now opens that screen through the app UI.

Android receiver guidance: https://developer.android.com/develop/background-work/background-tasks/broadcasts

## Automated validation

The complete library and app JVM suites plus debug APK assembly were run on MASTER-PC using Java 21 / Android SDK 36 / NDK 27.2.12479018. Final suite: **153 tests**, covering the existing scanner/USB policies plus Bluetooth identity, name/UUID hints, retry boundaries, GATT write mode, RSSI refresh coalescing and an actual recording TelegramWriter boundary.

Mock transport regressions verify that an unknown adapter receives identification only; verified identities allow read-only PID/DTC/VIN requests; clearing/control/coding/security/reset and multiline injection never reach the delegate; reconnect requires a fresh identity.

These tests do not emulate Android's Bluetooth controller, pairing UI, RFCOMM radio link or real GATT peripheral.

## Steam Deck evidence

- In-place APK updates succeeded; package/version and the existing first-install timestamp were recorded. No uninstall, clear-data, Bluetooth database reset or preference rewrite was used.
- Bluetooth radio ON, Nearby devices access granted, 0 paired adapters.
- Classic: discovery completed and returned **7 nearby devices** after receiver correction.
- BLE: discovery completed and returned **8 nearby peripherals**, with **0 visible known serial profiles**. Names/addresses were displayed in the app but no peripheral was selected.
- No pairing, adapter identification exchange or vehicle command was initiated in physical QA.
- Eight workspace destinations opened in portrait via bottom navigation/More. Garage, Scan, Reports and Connection opened in 1280×800 landscape via the sidebar. Screenshots and UI bounds were captured and inspected.
- Rotation was temporarily locked for landscape screenshots and restored to the original `free` state.
- Existing TOPDON USB enumeration remained visible. CP006 did not detach drivers or retest the already-completed USB claim/restore checkpoint.
- Reproducible script: `scripts/qa/cp006-device-smoke.ps1`. It never selects a discovered adapter or sends diagnostic payloads.

Full build/install identity, signing, final smoke results and archive hashes are recorded in the companion CP006 artifact-identity report.

## Performance evidence and limits

Initial navigation sample: 1,187 rendered frames, 48 janky (4.04%), p50 5 ms, p95 22 ms, p99 65 ms.
Initial connection/discovery sample: 321 rendered frames, 35 janky (10.90%), p50 5 ms, p95 34 ms, p99 97 ms.
These samples include Activity transitions, UI automation and discovery updates. They are not sustained chart benchmarks or proof of smooth live diagnostics. RSSI redraw coalescing was added in response; final measurements are kept with the artifact evidence. No video-based smoothness claim is made.

## Acceptance and external blockers

| Capability | Evidence |
| --- | --- |
| Classic/BLE discovery on Deck | Physically observed |
| Android permission handling, empty states and UI routes | Device observations and prior checkpoint coverage |
| Read-only request/identity guard | JVM and recording-writer tests |
| RFCOMM/GATT connection to a real OBD adapter | **Unverified — no confirmed authorized adapter available** |
| Pairing with an OBD adapter, link loss and real reconnection | **Unverified** |
| VIN, DTC and PID reads from a vehicle | **Unverified** |
| Saved report containing actual vehicle readings | **Unverified** |
| Third-party scanner interoperability with TOPDON | **Unverified** |
| Enhanced Chinese/global manufacturer modules, ABS/SRS/body/EV | **Unsupported/unverified; profiles are metadata** |
| Coding, flashing, DTC clearing and actuators | Disabled |
| Sustained live-chart performance | Unverified |

Physical acceptance requires a powered, authorized ELM327/STN-style adapter and vehicle with exact model/firmware/transport documented. Until then no all-brand or physical compatibility claim is made.

## Pipeline and rollback

No scheduled AI cycle was started. The 90% Codex quota gate, overlap lock, external Sol/Medium worker and runner handoff were not exercised; their status is unverified.

The prior 0.5.1 archive is preserved. Install the new APK with `adb install -r`; never uninstall or clear data to test an update. Android downgrade may require an explicit engineering downgrade flag and is not performed automatically. A corresponding source archive includes the pinned plugin and original licence/attribution; signing keys, credentials, SDK paths and caches are excluded.
