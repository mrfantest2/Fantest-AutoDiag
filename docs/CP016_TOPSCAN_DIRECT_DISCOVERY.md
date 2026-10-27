# CP016 — TOPDON TopScan direct integration discovery

## Objective
Use the existing physical TOPDON TopScan adapter directly from Fantest AutoDiag without requiring the TOPScan application during normal operation. No substitute adapter.

## Verified evidence (2026-10-27)
- Steam Deck Android Bluetooth enabled.
- Bonded BR/EDR device: TopScan07DS (address retained only in local system inspection; excluded from this document).
- Previous controlled SPP connection succeeded, but standard ELM327 ATZ returned no identity bytes. This does not establish an ELM327 interface.
- No verified TOPDON public SDK or protocol specification is available in the project.
- Existing CP014/CP015 offline playback tools are supporting evidence utilities, not the independent adapter driver.

## Vendor constraints
TOPDON support publicly states that TopScan works with the TOPScan app. Their support documentation recommends establishing Android Bluetooth pairing through that app. Third-party interoperability must therefore be treated as unsupported until TOPDON confirms otherwise.

## Implementation gates
1. Obtain a documented and authorized communication interface from TOPDON or a validated specification.
2. Confirm service identity and read-only session behavior without accessing vehicle control functions.
3. Implement a separate, opt-in adapter transport with explicit timeout and disconnect handling.
4. Verify vehicle-independent connection tests before any diagnostic operation.
5. Permit only documented, supported, read-only diagnostic requests after review.

## Non-goals
No vehicle actuation, code clearing, firmware modifications, security bypasses, or assumption that TOPDON vehicle-brand downloads are reusable by AutoDiag.

## Current result
Hardware discovered and bonded; direct AutoDiag communication remains unverified. CP016 is discovery stage, not completed integration.


## Follow-up inspection
- AutoDiag installed package targetSdk 36, versionCode 19.
- Android BLUETOOTH_CONNECT and BLUETOOTH_SCAN runtime permissions already granted.
- Bluetooth manager reports TopScan07DS bonded as BR/EDR; no validated application-level adapter session yet.
- Existing project has BleCommService.java; reuse and audit current Bluetooth abstractions before creating a parallel connection stack.
- TOPDON's published TopScan support describes app-mediated pairing and does not provide a verified third-party protocol in the reviewed documentation.
- Keep protocol-specific operations disabled until a documented interface is obtained; generic ATZ nonresponse is not sufficient evidence of protocol support.

## CP016 on-device acceptance
- Commit d1191ee corrected the status button layout.
- Android debug build and unit-test tasks passed.
- Steam Deck ADB install -r returned Success.
- UI hierarchy confirms TOPDON adapter status is visible, enabled and clickable.
- On-device dialog returned: TopScan07DS (paired).
- Dialog correctly distinguishes paired device from verified diagnostic communication; no adapter commands were sent.
- Independent TOPDON protocol and live OBD diagnostics remain unverified.

## CP016 cached Bluetooth service evidence
- On-device acceptance for commit a634fa5 passed after ADB install returned Success.
- TopScan07DS: paired, Bluetooth Classic.
- Cached UUID: 00000000-deca-fade-deca-deafdecacaff (vendor-specific appearance; protocol unknown).
- Cached UUID: 00001101-0000-1000-8000-00805f9b34fb (Bluetooth SPP).
- These are cached Android device UUIDs, not proof of an application-level protocol or a successful diagnostic session.
- Previous SPP ATZ no-response remains unresolved; do not interpret the SPP UUID as ELM327 compatibility.

## CP016 interface research and implementation decision
- TOPDON's published TopScan documentation describes binding and connecting the VCI through the TOPScan app, and downloading vehicle-specific software inside that app. This does not establish a public third-party protocol or SDK.
- Android reports Classic SPP UUID 00001101-0000-1000-8000-00805f9b34fb plus vendor-specific UUID 00000000-deca-fade-deca-deafdecacaff. SPP identifies a transport service, not an ELM327-compatible command set.
- Existing AutoDiag BluetoothConnectionActivity routes Classic selection into standard ELM/STN scanner identification and OBD reads; BleCommService implements known generic GATT serial profiles. Neither establishes TopScan compatibility.
- Historical SPP ATZ probe produced no identity response. Do not automatically retry generic OBD initialization against TopScan or treat a connection as protocol support.
- Current decision: preserve read-only paired-device/UUID discovery and offline data analysis; defer any live TOPDON command transport until a documented and authorized message protocol can be verified.
- TOPDON support contact from published FAQ: support@topdon.com; request documented integration/API availability rather than assuming access to proprietary software packages.
