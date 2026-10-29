# CP011 resumed acceptance — 2026-10-27
Source baseline: cc079f1c0c9a86dadaafa6a638ecce5431eebe22; current patch includes candidate decoder UI and version 15.
Original CP011 workspace remains at 3e175e7 with all pre-existing overlays preserved. Integrated source used instead of regressing to older probe package.
Package win.fantest.autodiag; version 0.9.2-cp014-can-tools; code 15.
Automated JVM tests: 191; failures/errors 0. Debug/release/test APK builds successful.
APK SHA256: 1ef99fa1aa060b4312bf11a05c39b87a4f13b0143a1b9d31fc9964443b568ad4
## Independent gates
UI: PARTIAL. Historical CP013 physical CSV import/persistence/CSV+JSON export acceptance passed. New frame decoder UI not physically validated.
TRANSPORT: historical RFCOMM PASS; not repeated.
PROTOCOL: BLOCKED. ATZ returned zero bytes; no documented third-party SDK/wire interface found in this research.
OBD: UNVERIFIED. RAW CAN: UNVERIFIED. SIGNAL: UNVERIFIED.
Steam Deck: RDC offline; no authorized Deck target in MASTER-PC or 10ZIG ADB inventory. No new installation claimed.
## Functionality
Existing pluggable driver/capability architecture retained. TOPDON unknown driver cannot enable raw CAN or telemetry.
Listener: persisted imported CSV history, timestamp/ID/payload search, CSV/JSON export, explicit unsupported capture; clear display added without deleting history.
Decoder UI added for imported frames: start bit, length, Intel/Motorola DBC, signedness, scale, offset, sample interval frequency, save UNCONFIRMED candidate and JSON export.
Not complete: live-provider acquisition, live pause/resume, per-ID frequency table, saved-definition management, multi-session repeatability and physical confidence validation, candidate CSV export.
## Manufacturer evidence
https://service.topdon.com/portal/zh/kb/articles/topscan-faq documents USB-C powering Bluetooth pairing/activation.
https://service.topdon.com/portal/zh/kb/articles/topscan-carpal documents official binding/activation.
Neither establishes public USB/RFCOMM wire compatibility. No speculative probes or bypass attempted.
## Limits
No new physical screenshots/hardware logs obtained while Deck offline. Historical evidence remains preserved on Deck and MASTER-PC.
No public links until actual upload and HTTP verification succeeds.

## Distribution blocker
Authenticated HTTPS chunk_init returned HTTP 403 on 2026-10-27. No credentials printed and no access control changed. No new public URLs verified. Steam Deck physical acceptance blocked by offline device.


## Steam Deck physical QA and connection wording update — 2026-10-27
Source baseline b9abc00ed38742af402e255cae56e63e1cdcbf24; package win.fantest.autodiag; version 0.9.5-cp016-deck-qa / code 18.
Changed the listener notice to explicitly describe the recorded SPP probe as historical evidence, never a current live connection.
Validation: 191 JVM tests, failures=0, errors=0; debug and unsigned release builds succeeded. Debug APK SHA256 93F04B7185AAE95857124DA9E063AFAA3512E7D0E0F27AD55956435A998913DA. Debug certificate SHA256 a3c5765d65e8a763a0c165c78e7a9bfad17f389275680fab086b02d3999434ca matches the previously installed Deck APK. adb install -r succeeded; installed version and foreground CAN workspace verified. Existing saved synthetic recording remained available; no app data was cleared. Crash buffer was empty at post-install check.
Physical Deck UI: CAN Listener and Signal Finder accessible at 1280x800; disabled raw capture and explicit offline warning confirmed. Existing QA_SYNTHETIC_BASE/LABELED fixtures produced one byte-change hypothesis (heuristic score 0.451), never a confirmed signal. Decoder on the unchanged code path produced 144.0 for both fixture samples and 100.00 Hz, explicitly UNCONFIRMED; this validates synthetic offline processing only. Decoder dialog and results reviewed through device UI hierarchy; listener screenshot visually reviewed. CSV/JSON export and saved-definition management were not newly validated in this run.
Evidence on Deck: /sdcard/Download/AutoDiag-QA-20261027/ (screenshots and UI hierarchies). Vehicle-connected RFCOMM/ATZ evidence from earlier today remains /sdcard/Download/AutoDiag-car-test-20261027/: socket connected; ATZ received 0 bytes in ~2.2s; stopped without vehicle PID requests.
Independent gates: UI PARTIAL (tested controls only); TRANSPORT PASS (recorded SPP connection); PROTOCOL BLOCKED; OBD UNVERIFIED; RAW CAN UNVERIFIED; SIGNAL UNVERIFIED. No new hardware probes or vehicle commands were sent during this QA.
Deck startup repair: Always-on VPN configured with lockdown OFF. Bounded Bluetooth recovery invoked synchronously from BlissOS boot-complete after its prior background child was terminated by init. Originals backed up under /data/local/tmp/sda-startup-backup. Two consecutive automatic recovery boots verified: 032b1279-18d4-4708-ad22-b60dabaaddba and 9aa0c412-b64b-4441-ad8e-8ff0863d627f. Tailscale connectivity, local ADB, Bluetooth ON and recovery logs verified; pairings/identity preserved. This changes /system/etc/init.sh and may need reapplication after an OS update.
Remaining: documented TOPDON protocol/provider, real OBD/CAN evidence, physical signal repeatability, remaining catalogue/visual work and full workspace feature acceptance. No new public artifact links; prior Quick Upload HTTP403 remains last observed upload result and was not retested here.
## Official TopScan vehicle verification — 2026-10-27 22:47 Asia/Dubai
Existing linked account sign-in succeeded. Official app listed the matching TopScan device and marked manufacturer diagnostic software entitlement expired; no renewal, purchase, transfer or unbinding was performed.
Official Bluetooth connection reported successful. First Engine Inspection attempt failed to communicate with the ECU; vehicle ignition/engine state had not been confirmed. With ignition on, official Vehicle Status then reported ISO 15765-4 (CAN), MIL Off, 0 codes found, 5 monitors N/A, 6 monitors OK and 0 incomplete. Do not interpret this as a full all-module fault scan.
With engine stopped, official live data showed RPM=0 and speed=0. After the user explicitly started the engine, two screenshots at 22:47 showed both ECU response entries (7E8/7E9) at 847 RPM then 848 RPM; speed remained 0 MPH. Coolant ranged 194–197.6 F (90–92 C); calculated load changed 37.6% to 36.9%; short-term fuel trim also changed. This establishes engine-off/on responsiveness and live read-only telemetry IN THE OFFICIAL TOPSCAN APP.
No coding, actuator/component tests, adaptations, resets or DTC clears were selected.
Independent gates: official adapter/ECU communication and read-only OBD telemetry PASS. AutoDiag adapter command protocol still UNKNOWN/BLOCKED; its OBD source remains UNVERIFIED. Raw CAN acquisition and proprietary signal validation remain UNVERIFIED. ISO 15765-4 identifies the vehicle-side OBD protocol, not TOPDON's Bluetooth host protocol.
Screenshots remain on Deck under /sdcard/Download/AutoDiag-QA-20261027/: topscan-vehicle-status-pass.png, topscan-live-data-current.png, topscan-engine-running.png, topscan-engine-running-repeat.png. No account codes or credentials are included in this report.

## Photo build deployment update
AutoDiag 0.9.6-photo-compat / code 19 (source c33f5a8) installed on Deck via adb install -r; signing certificate matched and installed version was read back. Three VehiclePhotoLoaderDeviceTest instrumentation tests PASS on the actual BlissOS Android 13 Deck (sampled bounds, EXIF rotation, damaged input). JVM regression total remains 198 PASS from the previous build. These decoder tests do not replace Android 9/RP2+ physical photo-picker/restart acceptance or complete visual QA.

## Direct AutoDiag check after official activation — 2026-10-27 22:52 Asia/Dubai
After verified official-app engine-on readings (847–848 RPM), exited the official diagnostic session through its normal confirmation and stopped its process to release the adapter's single-client Bluetooth connection. Pairing/account binding were preserved.
Ran the existing debug-only ElmCompatibilityProbeActivity in the actual installed win.fantest.autodiag package, versionCode 19, once under this newly verified activation condition.
Device log: 22:52:50.873 RFCOMM CONNECTED; 22:52:50.874 TX ATZ (41 54 5A 0D); 22:52:53.083 RX bytes=0; STOP IOException NO_PROMPT; 22:52:53.084 CLOSED. No vehicle PID request was sent by AutoDiag. No additional command guessing, authentication bypass or further repeats.
AutoDiag Garage reopened. Logs/screenshot: /sdcard/Download/AutoDiag-QA-20261027/autodiag-activated-adapter-probe.txt and .png.
Current source AdapterArchitecture.TopdonUnknownDriver still advertises no OBD/CAN capabilities and returns no verified PID values. Do not enable polling by changing these flags.
Research on this date found no public documented TopScan Android diagnostic SDK/wire API. TOPDON's published GitHub SDK concerns thermal cameras, not proof of TopScan compatibility. Package intent/service metadata was inspected; generic messaging/deep-link entries do not establish a supported diagnostic API. No undocumented IPC was invoked.
Primary references: https://github.com/TopdonTechnology ; https://service.topdon.com/portal/zh/kb/articles/topscan-faq ; https://www.topdon.us/pages/faq . TOPDON documents USB-C powering/pairing and free generic OBD2 after software expiration. RLink J2534 documentation concerns different hardware and does not establish TopScan pass-through compatibility.
Conclusion: official-app OBD is physically verified; direct AutoDiag-to-TopScan integration remains blocked on a documented/authorized adapter interface. A compatible documented OBD adapter can use the app's separate standard OBD path; the ESP32 logger is a separate hardware/firmware path, not a replacement TOPDON driver. No purchase, renewal, support message or account transfer was performed.
