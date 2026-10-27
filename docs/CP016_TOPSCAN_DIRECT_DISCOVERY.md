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

