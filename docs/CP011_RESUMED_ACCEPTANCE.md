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

