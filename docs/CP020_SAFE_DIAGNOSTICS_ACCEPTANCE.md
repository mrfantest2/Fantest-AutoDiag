# CP020 Safe diagnostics and Android acceptance

Date: 2026-10-28, Asia/Dubai. Production HOLD. PR #1 remains draft.

**Newest checkpoint on this branch: [`CP021_RECORDING_HANDOFF_ACCEPTANCE.md`](CP021_RECORDING_HANDOFF_ACCEPTANCE.md) — recorded-diagnostics importer for converted official TopScan recordings; JVM 230 fresh; QA build v0.9.8/code21; Deck/S25 device acceptance pending Deck availability.** CP020 content below is preserved as history.

Current device workflow: Steam Deck is primary for development acceptance. S25 receives compatible update installations; active QA has moved to the Deck.

## Source and baseline reconciliation

Application/test source commit: `0d85f787c9203354ad94276cc8c67a58e5ae8cf0`.
Local development branch: `feature/cp020-safe-diagnostics`.
PR branch: `feature/adaptive-workspace`.
Baseline freshly read from GitHub PR #1: `dd79f7af109c03001c75724aec29b5281bba57ca`.
Isolated checkout: `C:\Projects\FantestAutoDiag-CP020`.
The separate cp016 branch at 8f2534f was inspected but was not merged into CP020.
In particular, no new TOPDON protocol driver or speculative integration scaffold was introduced.

The older PR description's 188 JVM/four Deck tests belongs to v0.9.1/code14.
The later 198 JVM count is consistent with 85 Android-module tests and 113 Java-library tests in this PR baseline.
The fresh baseline Android-module run executed its 85 tests; the final fresh run executes 100 Android-module and 113 library tests.
The three historical photo-loader device tests were rerun on S25 and passed.
A current device read, rather than the historical screenshot, confirmed S25 initially had v0.9.1/code14.
Deck initially had v0.9.6/code19. Historical physical evidence is not reused as CP020 acceptance.

## Implemented behavior

- Unknown Bluetooth candidates remain visible for cached metadata inspection.
- TOPDON/TopScan/CarPal names and the known adapter address cannot enter ELM identification, including a renamed ELM-like target.
- Picker selection, Classic/BLE service admission and outbound identity gating protect this boundary.
- Reset and unsolicited ELM-looking responses cannot enable a blocked target's commands.
- Classic retry uses the normal SPP UUID only. Reflective channel-1 fallback is removed.
- Hard-coded exported TOPDON RFCOMM/SDP/ELM debug probe activities are removed from the QA APK.
- TopdonUnknownDriver still has no telemetry, raw CAN or hardware timestamps and returns no readings/frames.
- Transport status distinguishes adapter identity and ECU compatibility. Saving vehicle evidence additionally requires verified adapter identity and a responding ECU.
- Adapter identity timeout is bounded at 15 seconds after transport establishment and cancels on identity success or disconnection.
- Unsupported identity replies ending with a prompt are rejected.
- Bluetooth permission revocation is handled at the relevant Android call sites.
- Picker system-bar insets and title display were corrected for S25.
- Offline imported-frame analysis adds ID/format grouping, elapsed-span frequency, positive interval range, repeated timestamps and input-order reversals.
- Existing bounded CSV import, recording history/filtering, Intel/Motorola signed/unsigned extraction, scaling, comparison, labeling and exports remain available.
- Android orientation constants, a Russian format-string mismatch, content-file intent authority and API26 theme compatibility were corrected.
- Modern USB diagnostics back navigation now stops the bridge on exit. Garage retains its existing modern callback and documented legacy back entry.

TOPDON's response is treated as final for CP020: no public Android SDK, documented third-party API or integration details are available. The official TopScan app is the supported diagnostic route for this adapter. No new contact, protocol search, RFCOMM probe, ATZ, PID or manufacturer command was sent to TopScan07DS.

## Automated verification

Fresh final command, forced to execute rather than reuse historical task results:

`gradlew.bat testDebugUnitTest :library:test --rerun-tasks --offline --no-daemon`

Result: BUILD SUCCESSFUL, 47 tasks executed.
100 Android-module tests in 18 suites plus 113 library tests in 13 suites:
**213 tests, 0 failures, 0 errors, 0 skips.**

New regression coverage includes six Bluetooth protocol safety tests, seven timestamp/group statistics tests, complete unsupported prompt rejection and protocol/ECU evidence gating.
The initial six safety tests reproduced four failures before the fix; the empty frequency implementation failed six of seven tests before implementation.

ELM/STN support is verified through deterministic identity/command fixtures, the existing OBD parser/library suite, an Android fake USB serial port and a real loopback TCP ELM fixture.
Allowed standard read-only services remain 01/02/03/05/06/07/09/0A; existing restricted manufacturer read allowlists are retained.
Clear/control/session/security/programming commands remain blocked.
No physical compatible ELM/STN adapter/vehicle session was available, so physical ECU compatibility is BLOCKED.

Build command:
`gradlew.bat testDebugUnitTest :library:test :androbd:assembleDebug :androbd:assembleDebugAndroidTest :androbd:lintDebug --offline --no-daemon`

Build and instrumentation assembly: PASS.
Lint execution completed, but lint is **not clean**: **169 errors (all MissingTranslation), 140 warnings**.
The repository already has abortOnError=false. A successful Gradle task therefore does not mean release lint acceptance.
The initial CP020 lint result was 191 errors/140 warnings; 22 nontranslation errors were corrected.
Remaining Gradle deprecation and Java deprecated/unchecked notices are recorded in the build log.

## APK identity

- Application ID: `win.fantest.autodiag`
- Version: `0.9.7-cp020-safe-diagnostics`, code `20`
- minSdk 26; target/compile SDK 36
- QA debug signing, v2 verification PASS
- Signing certificate SHA-256:
  `a3c5765d65e8a763a0c165c78e7a9bfad17f389275680fab086b02d3999434ca`
- Final APK SHA-256:
  `A451D336597717C894978FDDE522209D669BFC9A19CB1B578CB8C4E2B34755D2`

Before installation, both original installed APKs were pulled and their certificate fingerprint matched the new APK.
S25 install -r returned Success; code20/version and original first-install time were read back.
No uninstall, storage clear, pairing removal or account modification occurred.
This is a QA APK, not a signed production release.

## S25 physical acceptance

Connected through MASTER-PC ADB at 100.99.16.99:45555. Verified model SM-S938B, API37.
Bluetooth permissions were allowed.
Adapter metadata read through Android APIs:
TopScan07DS, BOND_BONDED (12), cached vendor UUID
`00000000-deca-fade-deca-deafdecacaff` and SPP UUID
`00001101-0000-1000-8000-00805f9b34fb`.
Bond state and cached UUIDs remained unchanged after inspection.

Final device command:
`am instrument -w -e class com.fr3ts0n.ecu.gui.androbd.SafeBluetoothDeviceTest,com.fr3ts0n.ecu.gui.androbd.TransportBoundaryDeviceTest,com.fr3ts0n.ecu.gui.androbd.ScannerDeviceTest,com.fr3ts0n.ecu.gui.androbd.CanOfflineDeviceTest,com.fr3ts0n.ecu.gui.androbd.VehiclePhotoLoaderDeviceTest -e fixture_provider direct win.fantest.autodiag.test/androidx.test.runner.AndroidJUnitRunner`

**13 tests PASS, 0 failures/skips**, 25.919 seconds:
six safety/metadata/lifecycle tests, two transport boundary tests,
one scanner simulation/navigation test, one offline analysis acceptance test, three photo tests.

The offline test's explicit provider mode delivers a real MediaStore content URI into the production result handler. It verifies parsing, persisted recordings, Activity recreation, labels, 100 Hz fixture statistics and Signal Finder comparison. CSV and JSON export use the real native Create Document UI and their output is read back and checked.
**This mode does not verify choosing an import file in the native picker.**
The separate default native import-picker test failed to locate its generated fixture on S25.
Readiness/search-action adjustments did not establish a passing native import-picker result.
Those failure logs are retained; native import-picker acceptance remains FAIL/NOT VERIFIED.
No imported or synthetic fixture is labeled as a TopScan capture.

Screenshots of the corrected metadata dialog, frequency statistics and Signal Finder were visually reviewed.
The existing AutoDiag launcher icon opens GarageActivity. Garage was left open after testing.
Extended performance/battery/soak and full manual coverage of every Android screen are NOT VERIFIED.

## Steam Deck acceptance

The initial offline result was superseded by the 2026-10-28 follow-up.
MASTER-PC confirmed SDA online in Tailscale and Jupiter through ADB.
Port 45555 repeatedly dropped; the confirmed 5555 endpoint was used after targeted reconnect.
No global ADB server reset, pairing change, account modification or system reboot was performed.

The freshly pulled code19 APK matched the expected signing certificate.
The existing checksummed code20 QA APK was installed with install -r; Android returned Success.
Version 0.9.7-cp020-safe-diagnostics/code20 was read back with the original first-install timestamp, 2026-10-23 20:33:31.
Installed update timestamp: 2026-10-28 10:25:13 Asia/Dubai.
The installed base.apk SHA-256 was computed on the Deck and exactly matched:
A451D336597717C894978FDDE522209D669BFC9A19CB1B578CB8C4E2B34755D2.

**13 Deck Android tests PASS across two completed runs, 0 failures/skips:**
- Eight safety/metadata/identity-timeout/transport tests: OK (8 tests), 1.877 seconds.
- Five native offline/scanner/photo tests: OK (5 tests), 24.731 seconds.

The Deck offline test used the default native import picker, without fixture_provider=direct.
Native CSV selection/import, persistent history/recreation, labels, 100 Hz statistics, Signal Finder comparison,
native Create Document CSV/JSON export and output readback all passed.
These synthetic recordings retain explicit offline/unverified provenance.
The earlier S25 import-picker failure remains separate; it is not fixed by Deck acceptance.

Wi-Fi logs showed underlying network reconnection around an ADB interruption.
CPU/load and power checks did not show the device suspended; Tailscale's process remained present.
This establishes a transport interruption during that run, not a proven root cause for every disconnect.
The five-test run was therefore launched locally on the Deck with a finite background runner, preserving output and exit status through host disconnects.
The runner has a PID check to avoid launching a duplicate of its own active job and exits after completion.
Source: scripts/qa/cp020-deck-ui.sh. Android sh -n passed, and the actual run wrote exit status 0.
No permanent daemon, network service or new Android application was added.

1280x800 landscape screenshots of Bluetooth metadata, offline frequency and Signal Finder were visually reviewed.
Header/actions, data rows, dialogs and comparison results were visible and legible.
Current Bluetooth Repair status was read without triggering repair:
radio ON, desiredOn=true, controller hci0, power on, automatic=true, busy=false.
GarageActivity was reopened for continued Deck work.

Evidence: C:\Projects\CP020-deliverables\deck.
S25 remains installed on code20; no further S25 UI testing was performed during this device switch.
Tablet portrait coverage, complete manual screen coverage, extended sleep/resume/battery/performance and physical ELM/STN vehicle acceptance remain NOT VERIFIED.

## Acceptance matrix

| Requirement | Result |
| --- | --- |
| Bluetooth metadata inspection on S25 | PASS |
| TOPDON protocol state | PASS: unknown/unsupported |
| Unsupported command prevention | PASS: JVM sink and Android pre-socket/pre-GATT guards |
| Bluetooth transport | Historical evidence only; no new adapter probe |
| TOPDON direct diagnostics | BLOCKED: no supported integration interface |
| TOPDON live telemetry | UNAVAILABLE |
| TOPDON raw CAN | UNAVAILABLE |
| ELM/STN read-only diagnostics | PASS within fixtures/loopback; physical vehicle BLOCKED |
| Offline CAN processing/history/filtering/decoding | PASS in tests and provider-based device acceptance |
| Native CSV import file selection on S25 | FAIL / NOT VERIFIED; fixture not located by test |
| Frequency and Signal Finder | PASS on synthetic imported fixtures |
| Native CSV/JSON export | PASS on S25, output read back |
| S25 UI/lifecycle/photos | PASS within 13 selected tests; full/soak NOT VERIFIED |
| JVM tests | PASS: 213 fresh, 0 failures/errors/skips |
| QA APK | PASS: built, signature verified, checksummed |
| S25 deployment | PASS: compatible in-place code20 update |
| Steam Deck deployment/UI | PASS: code20 in-place update, 13 tests, landscape screenshot review |
| Release lint | FAIL: 169 translation errors and 140 warnings |
| PR #1 | Draft; CP020 scope/evidence update |
| Production | HOLD |

## Remaining evidence needed

1. Native S25 import-picker acceptance using a visible user-selected CSV fixture; current default picker test remains failed.
2. Extend Deck acceptance to portrait/manual all-screen coverage and sustained sleep/resume/performance. Code20 deployment and 13-test landscape acceptance are now PASS.
3. Physical compatible ELM/STN hardware and vehicle evidence for identity, read-only requests, timeouts/reconnection and live telemetry. Existing TOPDON is not used as an ELM substitute.
4. Resolve the 169 translation lint errors and review 140 warnings before release validation can pass.
5. Extended lifecycle/performance/battery testing and all-screen manual UI acceptance.
6. TOPDON direct diagnostics/raw CAN remain unavailable under the manufacturer's confirmed interface limits; this checkpoint adds no workaround.

## Evidence and artifacts

MASTER-PC directory: `C:\Projects\CP020-deliverables`.
Includes final QA APK, signature/hash metadata, pre-update APKs, test/build logs,
S25 metadata and scanner/offline screenshots. Failed picker evidence is retained separately.
Private raw device dumps and unrelated device identifiers are not committed to GitHub.

The exact source change list follows.

- `M `: `androbd/build.gradle`
- `M `: `androbd/src/androidTest/java/com/fr3ts0n/ecu/gui/androbd/CanOfflineDeviceTest.java`
- `A `: `androbd/src/androidTest/java/com/fr3ts0n/ecu/gui/androbd/SafeBluetoothDeviceTest.java`
- `M `: `androbd/src/debug/AndroidManifest.xml`
- `D `: `androbd/src/debug/java/com/fr3ts0n/ecu/gui/androbd/ElmCompatibilityProbeActivity.java`
- `D `: `androbd/src/debug/java/com/fr3ts0n/ecu/gui/androbd/TopdonRfcommProbeActivity.java`
- `D `: `androbd/src/debug/java/com/fr3ts0n/ecu/gui/androbd/TopdonSdpProbeActivity.java`
- `M `: `androbd/src/main/AndroidManifest.xml`
- `M `: `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/BleCommService.java`
- `M `: `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/BleDeviceListActivity.java`
- `M `: `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/BluetoothConnectionActivity.java`
- `M `: `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/BluetoothIdentityGate.java`
- `A `: `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/BluetoothProtocolPolicy.java`
- `M `: `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/BtCommService.java`
- `M `: `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/BtDeviceListActivity.java`
- `A `: `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/CanTraceAnalysis.java`
- `M `: `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/CanWorkspaceActivity.java`
- `M `: `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/CommService.java`
- `M `: `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/GarageActivity.java`
- `M `: `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/MainActivity.java`
- `M `: `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/ScannerPresentation.java`
- `M `: `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/usb/UsbDiagnosticsActivity.java`
- `M `: `androbd/src/main/res/values-ru/strings.xml`
- `M `: `androbd/src/main/res/values/styles.xml`
- `M `: `androbd/src/test/java/com/fr3ts0n/ecu/gui/androbd/BluetoothIdentityGateTest.java`
- `A `: `androbd/src/test/java/com/fr3ts0n/ecu/gui/androbd/BluetoothProtocolSafetyTest.java`
- `A `: `androbd/src/test/java/com/fr3ts0n/ecu/gui/androbd/CanTraceAnalysisTest.java`
- `M `: `androbd/src/test/java/com/fr3ts0n/ecu/gui/androbd/ScannerPresentationTest.java`
