# CP017 TOPDON Protocol Integration

## Source baseline
Parent commit: 3f25ffd. CP017 introduces TopdonAdapterDriver.java and TopdonAdapterDriverTest.java.

## Confirmed hardware
TopScan07DS, Bluetooth Classic, paired, SPP/RFCOMM connection observed previously. Cached SDP UUIDs: 00001101-0000-1000-8000-00805f9b34fb and 00000000-deca-fade-deca-deafdecacaff. Prior ATZ yielded zero bytes; ELM327 compatibility unverified.

## Manufacturer interface
No verified public third-party protocol/SDK. Manufacturer's official TOPScan application controls VCI activation and vehicle-specific diagnostic software. Authorized SDK, protocol framing, authentication and ECU access remain external dependencies. Do not bypass these controls.

## Architecture
Dedicated fail-closed TopdonAdapterDriver separates transport, documented protocol, negotiation, authorization, ECU access and raw CAN capability. It never maps SPP connection to OBD readiness. A Protocol interface requires an explicit documented implementation; Session provides structured read-only framing, response parsing, timeout parameter validation, connect/close lifecycle and deterministic fake transport. The driver is currently an offline integration seam, not an active RFCOMM driver. No speculative commands are enabled.

## CAN Listener and Signal Finder
Existing offline CAN trace parser, recording repository, candidate ranking and DBC Motorola/Intel signal decoder preserved. Their results remain offline hypotheses, not actual TOPDON captures. Remaining scope: deeper frequency analysis, saved definitions and UI refinements.

## Tests and Android
Gradle :androbd:testDebugUnitTest :androbd:assembleDebug passed, 94 tests across 18 suites, 0 failures/errors. Four new deterministic driver tests. APK SHA-256: CF97A1B15E0F268547E626CD65150AAB56D8C9B2CC602FFE9B2717A61BC38ECF.

## Acceptance gates
Bluetooth: paired and historical RFCOMM connected; current stability not soak-tested.
Protocol: BLOCKED (documented interface unavailable).
Adapter identity: BLOCKED (no verified application-level response).
OBD: BLOCKED (no genuine ECU response).
CAN: BLOCKED (no genuine raw CAN).
Signal Finder: offline deterministic decoder tests only; genuine vehicle signal validation blocked.
Android: build and automated tests passed; deployment acceptance pending.
Delivery: Quick Upload and link verification pending.

## Safety
No TOPDON proprietary messages, firmware modifications, activation bypass, ECU writes or vehicle actuation.
