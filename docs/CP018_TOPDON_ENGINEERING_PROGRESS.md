# CP018 TOPDON engineering progress

Date: 2026-10-28, Asia/Dubai. This is a tested development checkpoint, not completed independent TOPDON diagnostics.

## Source
Starting commit: 12cf371.
Ending implementation commit: 2f1bbd77f8505efb732729c613162bbf8850805f.
Driver fix commit: 3a01d0bfd1a212a5500552d57348b1550b877332.
Branch: feature/cp016-topscan-direct-discovery, pushed without force to mrfantest2/Fantest-AutoDiag. Exact remote implementation SHA verified with git ls-remote.
The original origin remote points to upstream AndrOBD; pushes used the explicit Fantest repository URL.
Reviewed CP011 resumed evidence, CP014/CP015 acceptance and CP016/CP017 integration reports. Historical acceptance remains separate from this run.

## Changed files and implementation
- TopdonAdapterDriver.java: release partially connected transport after open failure; close sessions after exchange/response failures; reject empty wire/parsed responses; clear stale protocol-unavailable failure when a documented protocol is registered.
- TopdonSessionSafetyTest.java: six synthetic regression tests for cleanup, empty request/response, timeout validation and fail-closed documented registration.
- CanWorkspaceActivity.java: remove wording implying a current connection; clarify offline imported/transcribed provenance and unverified source units.
- tools/topscan_playback/topscan_recording_csv.py: bounded, standard-library converter for a selected recording row export, with explicit unit uncertainty and unknown time.
- tools/topscan_playback/test_topscan_recording_csv.py and README.md: six deterministic converter tests and workflow/limits.

The existing dedicated driver interfaces remain a foundation. No real TOPDON framing, authentication, protocol negotiation or ECU session implementation was invented. The Session timeout is a validated parameter delegated to its Transport; this checkpoint does not implement an RFCOMM deadline controller or prove real timeout behavior.

## Saved recording investigation and working offline path
The selected official-app recording was read through authorized read-only SQLite queries, restricted to its recording ID. No account tables, credentials or binding data were extracted.
There are 562 ordered rows: an initial 49-parameter snapshot and 561 single-parameter deltas, totaling 610 parameter events. Only indices 0 through 10 receive subsequent updates; RPM entries are initial snapshot values, not a continuously sampled RPM series.
Temperature metadata is inconsistent: initial 195.8 carries deg.C, later deltas contain 91. Do not infer a physical unit from this file alone.
The converter preserves each display value, reconstructs parameter identity by index, flags every source unit UNVERIFIED, and emits no playback_ms. It rejects unknown/reordered deltas and incompatible fields. No interpolation, rate, timestamp or temperature normalization is fabricated.
Actual recording and converted CSV remain private device evidence, outside the public repository/source ZIP.
AutoDiag opened the converted CSV through Android's document picker and displayed TOPDON playback: 610 measurements. UI hierarchy and screenshot confirm provenance, units and time-unknown warnings. Preview text is bounded and may be truncated; parsing/count covers all 610 events.
This is offline playback of data recorded by the official application, not native AutoDiag OBD or raw CAN.

## Tests
Before driver fixes: six new regression tests ran; four failed as expected, two existing guards already passed.
After fixes: full requested :androbd:testDebugUnitTest and :androbd:assembleDebug --offline --no-daemon passed, 100 tests across 19 suites, zero failures/errors.
Converter: six tests failed against the initial stub, then all six passed under Python 3.12 locally and Python 3.13 on 10ZiG. Actual private recording converted successfully to 610 events.
Existing Gradle deprecation/compiler warnings remain. This checkout's prior CP017 baseline was 94 JVM tests; older reports with other totals are not new results for this branch.

## Android deployment and validation
Package win.fantest.autodiag, debug versionCode 19, versionName 0.9.6-photo-compat retained.
Signing certificate SHA-256 matched installed debug certificate: a3c5765d65e8a763a0c165c78e7a9bfad17f389275680fab086b02d3999434ca.
Final adb install -r returned Success; installed package/version/update time read back. No data clearing or uninstall.
CAN Listener displayed corrected unavailable status and preserved the existing synthetic saved recording. TOPDON status reported Bluetooth disabled; no connection was attempted. Signal Finder loaded preserved baseline/labeled synthetic selections. No fresh physical signal decoding or full Scanner acceptance is claimed.
Actual document-picker import and 610-event playback passed; screenshot visually reviewed.
One UIAutomator hierarchy dump crashed inside AccessibilityNodeInfoDumper while navigating the system picker. Retry succeeded. This was an automation-tool failure, not an observed AutoDiag crash. Crash-buffer checks found no AutoDiag entry in the inspected output.
APK SHA-256: C987B1DDC2F530989B01219DC50AB5AAAE7182AFCFA335CB0F9ABD3612FF84A4.
Evidence: C:\Projects\CP018-deliverables\evidence (listener, Signal Finder and playback XML; screenshots). The raw recording is not included in the distributable source.

## Protocol findings and missing manufacturer interface
Historical SPP connection and cached Classic/vendor UUIDs remain transport evidence only. No repeat ATZ, undocumented proprietary commands, ECU writes, firmware changes or authentication bypass were attempted.
The project still lacks an authorized TopScan07DS framing specification, command definitions, initialization/authentication flow, response parser, ECU envelope and raw-CAN interface. A documented manufacturer integration interface remains necessary for a real driver. This checkpoint does not claim an exhaustive new SDK search.
Official TopScan read-only ECU data was verified in earlier CP011 evidence. It does not establish native AutoDiag protocol compatibility.

## Independent acceptance gates
| Gate | Result |
| --- | --- |
| Bluetooth | Historical RFCOMM connection only; currently disabled/disconnected, stability not retested |
| Protocol | BLOCKED: no documented authorized implementation in project |
| Adapter identity | No native AutoDiag identity response verified |
| OBD | Official-app historical evidence only; native AutoDiag UNVERIFIED |
| CAN | Genuine raw acquisition UNVERIFIED; existing offline tools retained |
| Signal Finder | Synthetic tests/UI only; vehicle repeatability UNVERIFIED |
| Android | Build, 100 JVM tests, preserved-data installation and offline playback PASS |
| Delivery | GitHub implementation pushed and SHA verified; local APK/source package prepared separately; public APK link pending |

## Delivery and remaining work
Local deliverables directory: C:\Projects\CP018-deliverables.
Quick Upload HTTPS page returned 200. Its published AI Transfer Guide requires a token or authenticated browser session; no upload credential was available in the checked environment. No authenticated upload or public download URL is claimed. No bypass, production release or merge was performed.
Remaining: manufacturer-documented protocol; real RFCOMM lifecycle/deadline integration and structured failure states; native read-only OBD; genuine raw CAN; physical signal repeatability; deeper frequency/saved-definition workflows and full Scanner/UI acceptance. Consumer-level official recording export/import remains unverified; the converter uses a manually selected engineering database export.

## Bluetooth repair follow-up, 2026-10-28
The earlier Bluetooth-disabled result is superseded by this targeted maintenance run.
Found Android Bluetooth repeatedly crashing while the internal controller appeared as hci1; recovery restored hci0. USB power/control was auto and runtime suspended. Crucially, driver reattachment reset the old script's prior on setting back to auto.
Updated the existing bounded root recovery script to pin the verified internal USB controller awake on each pass and after driver reattachment. Original backed up first; no pairing reset, firmware update, ADB change or reboot.
Verified Android shell syntax, an OFF/ON cycle, controlled USB reattachment/recovery and subsequent ON state for 1m47s. Final controller hci0, power policy on, runtime active; TopScan07DS remained in the Bluetooth dump. This is restored Bluetooth transport availability, not an adapter connection or ECU response.
Installed script SHA-256 matches tools/steamdeck-bluetooth/service.sh: 3f0843c8b7ac8be213010edf431e72ff715e24d4c5dfc63d7e960b1721721b8d.
The source, target identity guard, backup path and limitations are recorded in tools/steamdeck-bluetooth/README.md. Full reboot, overnight and physical sleep/resume validation of this update remain pending; the ultimate cause of every controller-renumbering event is not established.
No resident watchdog or ongoing CPU polling was added. The prior system init hook remains installed.

Direct-integration research resumed: TOPDON's public TOPDONOBD repository README describes an iOS application using ELM327 adapters. It does not establish a documented TopScan07DS interface or justify repeating ATZ. Thermal is a separate SDK.
Primary sources inspected: https://github.com/TopdonTechnology/TOPDONOBD and https://github.com/TopdonTechnology .
The manufacturer FAQ continues to describe official-app pairing/activation: https://service.topdon.com/portal/zh/kb/articles/topscan-carpal .
No unsupported commands were sent. Main goal remains native AutoDiag read-only OBD using the existing TopScan; missing authorized model-specific interface remains the critical dependency.
