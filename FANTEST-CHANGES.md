Fantest AutoDiag 0.1.0-core, derived from AndrOBD V2.7.10 by fr3ts0n and contributors, GPL-3.0. Vehicle workspace, profile storage, references and separate package added. Upstream protocol engine retained. Full corresponding source included. Manufacturer-specific coding/flashing and live vehicle compatibility are not implemented or verified in this core.


0.2.0-workspace: documented original phone/tablet concepts; native adaptive shell; modern Android tab Back callback; unchanged scanner engine/profile keys. See docs/qa/2026-10-24-workspace-checkpoint.md for tested code, UI checks and open performance/hardware work.


0.3.0-integrated: built-in USB permission/diagnostic UI, guarded bridge service and JNI driver restoration; refined native Garage visuals and USB presence refresh. Deck-only current QA:124JVMtests,13UIchecks, zero-payload claims and both cdc_acm bindings restored. See docs/qa/2026-10-24-integrated-usb-checkpoint.md. ELM/live vehicle/third-party compatibility remains unverified.


0.4.0-bluetooth: explicit Classic ELM327/SPP and supported BLE transport selection beside USB; permission/unavailable-radio handling; picker lifecycle guards; numeric-key scanner reopen fix; user radio state retained on exit. Deck Bluetooth package restored without pairing reset, ADB returned non-root; radio ON and actual BLE discovery verified.131tests pass. No actual OBD adapter/vehicle session verified. See docs/qa/2026-10-24-bluetooth-checkpoint.md.
