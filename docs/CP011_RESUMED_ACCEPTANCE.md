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