# CP011 — CAN Listener & Signal Finder

## Architecture and transport gate
Create two Scanner-adjacent tabs: CAN Listener and Signal Finder. All functionality is strictly read-only. TOPDON TopScan07DS has demonstrated SDP discovery and a successful RFCOMM SPP socket, but **raw CAN frame streaming, adapter command language, and vehicle ECU access are not established**. Do not send ELM327 monitor commands such as ATMA or ATSH until the adapter's protocol is positively identified and supports those commands. Never claim SPP implies ELM327 or unrestricted CAN access.

## CAN Listener
Transport states: paired, SDP verified, RFCOMM connected, adapter identified, raw CAN supported, capturing, unsupported protocol, disconnected. Capture source, monotonic timestamp, 11-bit or 29-bit arbitration ID, DLC, data bytes, frame direction, and transport errors. Timestamp capture at reception. Bounded ring buffer and append-only CSV export. Preserve raw bytes; do not infer frames from formatted text. Use passive receive-only capture; no transmit, ECU writes, active tests, or bus injection.

## Signal Finder
Record baseline and labeled windows, each with start/end times and safe action annotation. Candidate workflows: ignition OFF vs ON with vehicle parked; accelerator pedal released vs pressed with engine OFF only if vehicle permits; engine RPM observation while stationary and securely parked. Never prompt throttle changes with engine running. Compare each ID's payload-byte variability, periodicity, bit masks, lag, repeatability, and baseline drift. Rank candidates, but mark them unverified until repeated independent recordings agree with an external trusted reference. Use known SAE J1979 Mode 01 PIDs (e.g. 0C RPM, 49 accelerator pedal position D) only when the adapter genuinely supports OBD-II request/response. OBD PID responses are not equivalent to arbitrary raw CAN broadcasts.

## Validation
Separate known/unknown ID; byte offset, endian, signedness, bit length, scale, offset, unit, confidence, sample count, conditions, evidence file. Require multi-session confirmation and guard against false positives due to correlated changes, multiplexed frames, counters, checksums, and gateway filtering. Export raw captures plus inferred DBC-like candidate definitions. Display 'Candidate' until confirmed; do not promise a complete vehicle payload map.

## Acceptance gates
1. Verify adapter command language with a read-only identity exchange.
2. Verify genuine raw CAN monitor support without sending arbitrary CAN frames.
3. Implement parser + ring buffer + bounded logs.
4. Build CAN Listener tab and Signal Finder tab.
5. Validate using recorded/synthetic CAN samples before any physical testing.
6. Only then conduct stationary read-only captures and validate identified signals.

## Current outcome
SPECIFICATION ONLY. No live CAN frames captured; no signal IDs decoded. The existing CP010 app and concurrent scanner changes remain preserved.
