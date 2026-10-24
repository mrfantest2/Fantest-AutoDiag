Fantest AutoDiag 0.1.0-core, derived from AndrOBD V2.7.10 by fr3ts0n and contributors, GPL-3.0. Vehicle workspace, profile storage, references and separate package added. Upstream protocol engine retained. Full corresponding source included. Manufacturer-specific coding/flashing and live vehicle compatibility are not implemented or verified in this core.


0.2.0-workspace: documented original phone/tablet concepts; native adaptive shell; modern Android tab Back callback; unchanged scanner engine/profile keys. See docs/qa/2026-10-24-workspace-checkpoint.md for tested code, UI checks and open performance/hardware work.


0.3.0-integrated: built-in USB permission/diagnostic UI, guarded bridge service and JNI driver restoration; refined native Garage visuals and USB presence refresh. Deck-only current QA:124JVMtests,13UIchecks, zero-payload claims and both cdc_acm bindings restored. See docs/qa/2026-10-24-integrated-usb-checkpoint.md. ELM/live vehicle/third-party compatibility remains unverified.


0.4.0-bluetooth: explicit Classic ELM327/SPP and supported BLE transport selection beside USB; permission/unavailable-radio handling; picker lifecycle guards; numeric-key scanner reopen fix; user radio state retained on exit. Deck Bluetooth package restored without pairing reset, ADB returned non-root; radio ON and actual BLE discovery verified.131tests pass. No actual OBD adapter/vehicle session verified. See docs/qa/2026-10-24-bluetooth-checkpoint.md.


0.5.1-scanner-safety: adaptive Scan/Live/Fault/Reports/Connection workspace and first-launch guard against implicit DEMO. Exact GitHub HEAD dda5cfcfdf7a1ca4eb35f12929108d2272680f4d built from clean source; 134 unit tests passed. Installed on Steam Deck; Bluetooth radio ON, app reports 0 paired adapters; BLE selector opens, no OBD session established. No vehicle writes or live compatibility claims. See docs/qa/2026-10-24-scanner-workspace-checkpoint.md for artifact hash, Deck observations and remaining verification.


0.6.0-cp006-bluetooth: Classic inquiry and Android system pairing; BLE discovery with service/RSSI evidence; bounded discovery/connect timeouts; cancellation and user-driven reconnection; ELM327/STN identity and read-only outbound command guard. Hardened legacy scanner startup, replaced the oversized logo with an honest offline diagnostic workspace, and labelled simulated/saved/cached data. 153 JVM tests pass; Deck-only UI and discovery evidence documented in docs/qa/2026-10-24-cp006-bluetooth-integration.md. Physical OBD/vehicle and enhanced brand compatibility remain unverified.


0.8.1-cp011-caracaltech (2026-10-25, modified by CaracalTech Motors (caracaltechmotors.com)): read-only adapter guard extended from Bluetooth to the USB serial and Wi-Fi transports; wire policy allows manufacturer read services (KWP 12/13/17/18/1A/21, UDS 19/22, 3E, session 10 01/03 only) and keeps writes, actuators, clearing, security access and programming blocked; DBC Motorola start-bit decoding fixed; hardware probes moved to debug builds; overlay permission removed; armeabi-v7a added. See NOTICE-CaracalTech.md.

0.9.0-cp013-offline-analysis (2026-10-25): integrate persistent external CAN recordings and offline byte-change comparison into the main package; retain CaracalTech attribution and DBC fixes; strict integration keeps ECU session changes / TesterPresent blocked, protects USB final byte writes, excludes probe implementations from release, includes exact plugin source. Original CP012 diagnostic package and artifacts preserved. Manufacturer profile compatibility and TOPDON raw CAN remain unverified.

## CP013 0.9.1 — 2026-10-25

FANTEST modified the CSV document-picker MIME filter to accept Android text/comma-separated-values and common provider aliases. Retained strict parser and transport protections. Corrected document search automation and added native CSV/JSON import/export acceptance with provenance checks.
