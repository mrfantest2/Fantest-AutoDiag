# CP011 CAN Listener & Signal Finder — Acceptance checkpoint

Date: 2026-10-24 (Steam Deck device time)

## Source and preservation
Isolated worktree C:\Projects\FantestAutoDiag-SDP-Probe from detached commit 3e175e720c465f60a32e1a849542759a2d28f395. Main checkout dirty scanner UI/test changes preserved. Separate package win.fantest.autodiag.sdpdiag, versionName 0.8.0-cp011-can-workspace, versionCode 10. Original win.fantest.autodiag CP010 unchanged. Debug build signed independently; no production signing touched.

## Hardware
TOPDON TopScan07DS 38:D6:E0:05:F9:D4: fresh SDP returned SPP UUID and vendor UUID, RFCOMM secure SPP socket connected in 3104 ms in previous test. Adapter identity, ELM327 command support, raw CAN monitor, CAN IDs and ECU measurements **not verified**. App deliberately blocks raw CAN acquisition rather than transmitting speculative adapter commands.

## Implementation
CanWorkspaceActivity: dedicated CAN Listener and Signal Finder navigable screens; Start/Stop records a clearly labeled empty unsupported-transport session; pause UI state, search field, filter explanation, clear confirmation, session history, CSV/JSON empty-frame export, guided observation labels, baseline/labeled buttons, persisted observation metadata, observation JSON export, comparison refusal when no real frames. No fabricated frames. These are minimal initial controls, not the full CAN parser, candidate-ranking engine, actual capture, or integrated production Scanner tabs. The activity lives in the separately installed diagnostic app.

## Build
:androbd:assembleDebug --offline: BUILD SUCCESSFUL in 25s, 64 tasks (20 executed, 44 up-to-date). APK 2,884,514 bytes. SHA-256 6C23939F15E8DA2D090D6766C8925F187961DDEE971BEFAEE053AFC194EF22F4. Steam Deck download checksum matched, adb install -r Success. Main Activity launch success.

## Steam Deck UI
uiautomator verified CAN Listener and Signal Finder buttons; Listener title, RAW CAN unavailable explanation, Start, History, Export CSV. Tapping Start changed control to Stop and showed 'Captured frames: 0 • Recording: ON'. Signal Finder verified title, Baseline, Labeled, Compare buttons. Baseline tap persisted an observation and UI displayed 'Recorded observation labels: 1'. Observation export displayed saved JSON path in app-specific external files. Screenshots saved on Steam Deck Termux ~/cp011-finder-verified.png and ~/cp011-observation.png. No live vehicle measurements or raw CAN frames acquired.

## Gaps / acceptance
PARTIAL — isolated UI and metadata/empty-export functions physically exercised; no full automated regression suite run; live capture, actual filtering, time-series signal decoding, candidate scoring, complete CSV/JSON round-trip and integrated original-package navigation not implemented. PASS RAW CAN: NO. PASS SIGNAL FINDER: NO. Do not interpret zero-frame session as verified vehicle recording.

## CP011 decoder checkpoint — 2026-10-24 20:22 device time
Added CanSignalDecoder.java pure Java classical CAN validation, hex parser, 11/29-bit IDs, bit extraction for Intel LSB0 and Motorola MSB0 conventions, signed values, physical scaling. This is not yet wired to acquisition/UI. Added CanSignalDecoderTest.java with 6 deterministic JVM unit tests; JUnit XML reports tests=6, failures=0, errors=0, skipped=0. :androbd:testDebugUnitTest --tests '*CanSignalDecoderTest' and :androbd:assembleDebug --offline both BUILD SUCCESSFUL in 8s. APK SHA-256 F5F8DA011A20534A174FC706340F40BC7BD2BAAD6FF1E40D7CDA1289FF3DE9A4. Steam Deck download SHA matched, adb install -r Success, CanWorkspaceActivity resumed, UI hierarchy confirmed CAN Listener and Signal Finder. Screenshot ~/cp011-next.png on Steam Deck. Existing CP010 package unchanged. Remaining: actual TOPDON adapter identification, raw CAN support, UI hookup, persistent frame capture, filtering, intelligent candidate ranking, and integration into original app. Overall PARTIAL.

## Next checkpoint — candidate-ranking engine and Quick Upload distribution
Added CanCandidateFinder.java offline byte-level baseline/labeled comparison with minimum two samples per group, change threshold, conservative candidate-only score cap (<0.75). Added CanCandidateFinderTest.java (2 synthetic tests). Gradle targeted tests CanCandidateFinderTest (2) and CanSignalDecoderTest (6): 8 passed, 0 failures; APK build SUCCESSFUL in 9s. Candidate engine is **not wired to live capture or UI**, cannot confirm signals, and is not a substitute for repeated validation.

Quick Upload confirmed both latest artifacts and SHA:
- APK: https://fantest.win/quick.php?get=29721c268fcfd96503d86fcb1cff645f SHA256 E96FEBA216CEB6733BFEC9DBF8172A721B172E1833EBBDB4930DD6D1F2496BFE
- Source snapshot ZIP: https://fantest.win/quick.php?get=eea9ec431e612a96abe67e975e556669 SHA256 317BA617E1DF74D5CBDE0CF02A2E3C891687EC68067461429BCA600B736672F5
Both authenticated uploads returned server IDs and checksums. Steam Deck downloaded latest APK through Quick URL, SHA matched, adb install -r Success, CanWorkspaceActivity launch Success. Original CP010 untouched. Overall PARTIAL; raw CAN and adapter identity unverified.

## Physical ELM327 compatibility gate — 2026-10-24 20:28 Steam Deck device time
Implemented isolated ElmCompatibilityProbeActivity, secure RFCOMM SPP and bounded ATZ read with byte-for-byte hex logging and prompt detection. Build SUCCESSFUL in 7s; APK SHA256 68E6194408166E183E1946C1BB840D381ECEA93095417D87EBD086E744CC8AAA. Steam Deck install -r Success, launch Success.
Actual log: 20:28:43.382 RFCOMM CONNECTED; 20:28:43.383 TX ATZ HEX 41 54 5A 0D; 20:28:45.591 RX ATZ bytes=0 HEX (empty); STOP IOException NO_PROMPT; CLOSED. No ATI, configuration commands, J1979 requests, ECU access, or CAN monitoring attempted. TOPDON ELM327 compatibility NOT CONFIRMED; no raw CAN or standard OBD-II support established. This negative response is not proof of proprietary protocol. Evidence: Steam Deck ~/autodiag-sdp-evidence/elm-compatibility-20261024.txt and elm-compatibility-20261024.png. Scope remains PARTIAL; hardware adapter command protocol blocker.

## Capability-gated driver and recording store checkpoint
Source baseline commit 3e175e720c465f60a32e1a849542759a2d28f395, isolated worktree with preserved uncommitted modifications. Added AdapterArchitecture.java (BluetoothTransport, AdapterDriver, AdapterCapabilities, DiagnosticSession, CanFrameSource, ObdTelemetrySource and explicit states); TopdonUnknownDriver reports UNSUPPORTED_PROTOCOL, no OBD, no raw CAN, no timestamps. Added CanRecordingStore.java bounded 20,000-frame store, filter, CSV and JSON serialization. Workspace now uses this store and shows explicit TOPDON capability state; still no live source, so no real frame recording or actual candidate ranking UI. Unit tests: 10 PASS (AdapterArchitectureTest 2, CanCandidateFinderTest 2, CanSignalDecoderTest 6), zero failures. Build successful in 6s. APK SHA256 C323655F954CCD5420B24ADC737E4105C18818AA495EFCB75875786B373AA939. Steam Deck APK download SHA matched, install -r Success, CanWorkspaceActivity foreground, uiautomator confirmed both tabs and 'UNSUPPORTED_PROTOCOL / RAW CAN UNAVAILABLE'; physical screenshot ~/autodiag-sdp-evidence/cp011-capability-ui.png on Steam Deck. Original production CP010 package untouched. Gates: UI PARTIAL, TRANSPORT PASS previously, PROTOCOL NO, OBD NO, RAW CAN NO, SIGNAL NO. TOPDON SDK protocol and activation not established. Evidence package will include available MASTER-PC report and diagnostic transcript; physical screenshots remain on Steam Deck unless separately transferred.

## CP011 distribution verification
Quick Upload server returned upload success and SHA256 for three files; HTTP HEAD requests from MASTER-PC returned HTTP 200 and correct content types for all three:
APK https://fantest.win/quick.php?get=54bf4166f576442f5a917cb0859a13d0 (SHA256 C323655F954CCD5420B24ADC737E4105C18818AA495EFCB75875786B373AA939)
Source https://fantest.win/quick.php?get=40528df5699148a0497daabd110fd87a (SHA256 184A491AD0925DC67F76B06D7E94EE662C6DCC0C9BEA0C560AE641D8DB016A69)
Evidence https://fantest.win/quick.php?get=b1b9e4e1a8fd39a3e868939ee18009c3 (SHA256 D402B3AD101778F7792E57D0275FD0D8A8BE68AC3E1F9AC0FFE7A14A262C2E2F)
Source ZIP: git archive of baseline plus selected CP011 modified/new files, no .git or credentials; submodule content not embedded. Evidence ZIP includes report, spec, summarized TOPDON physical log and checksum manifest; original screenshots and raw logcat remain on Steam Deck and are NOT embedded in evidence ZIP. Latest public artifacts were packaged before this final report addendum. Hardware adapter protocol remains blocked, no live ECU/CAN.
