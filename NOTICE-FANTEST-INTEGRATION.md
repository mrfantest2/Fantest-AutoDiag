# FANTEST integration of the CaracalTech review
Date: 2026-10-25 (Asia/Dubai)

The original submitted patch is preserved byte-for-byte at
docs/reviews/caracaltech/FantestAutoDiag-CP011-CaracalTech.patch.
SHA-256: 226db9a49e3fef3b859eec5c3ca202691004c72d6afb40e41fefab76e19f4bf7.
NOTICE-CaracalTech.md records the contributor's original changes and verification scope.
All AndrOBD/fr3ts0n notices remain.

The patch applied cleanly to an isolated copy of the CP012 diagnostic overlay on Git HEAD
3e175e720c465f60a32e1a849542759a2d28f395: 15 files, +197/-21.
The unchanged patch passed 178 JVM tests and Android debug/release assembly on MASTER-PC.
That is software validation, not physical USB/Wi-Fi/vehicle compatibility.

## Integration differences from the submitted proposal
- The final USB byte-write entry point is gated and canonicalized, in addition to writeTelegram.
- Strict read-only mode blocks DiagnosticSessionControl (10) and TesterPresent (3E).
  Data-read services remain gated by adapter identity. Unknown, write/control, security and
  programming services remain blocked. This deliberately narrows the proposal:
  diagnostic-session changes are not data reads.
  Reference: https://udsoncan.readthedocs.io/en/latest/udsoncan/client.html#diagnosticsessioncontrol
- Probe implementations, as well as manifest declarations, live under src/debug.
  They are not compiled or declared in release builds.
- The production package stays win.fantest.autodiag. VersionCode 13 / 0.9.0-cp013-offline-analysis
  identifies the integrated main app. Code 11 / 0.8.1-cp011-caracaltech identifies the isolated
  review proposal; the archived CP012 diagnostic APK used code 10 in a different package.
- armeabi-v7a, arm64-v8a and x86_64 are packaged. Physical 32-bit device operation is not yet verified.
- The submitted archive's omitted dependencies are supplied by the complete repository plus exact
  plugin commit 3bbf743c0e55fa7ebd84097f889a49d0a1619797, included in the corresponding-source ZIP.

## CP013 offline tools
Imported CSV recordings persist privately with external/unverified provenance. Baseline and labeled
recordings are selected explicitly; observation metadata and pair drafts survive navigation.
The Signal Finder ranks changed bytes by CAN ID, frame format and byte index. Scores are heuristics,
not identification probabilities or verified RPM/speed definitions. CAN capture remains unavailable
for the unidentified TOPDON protocol. No live frames or verified signal definitions are synthesized.
File replacement protects against ordinary partial-write failures; power-loss durability is not claimed.

The recorded TOPDON ATZ test returned zero bytes. It did not verify ELM327 compatibility and does
not by itself identify or conclusively rule out every possible adapter protocol/operating state.
No additional vehicle command is authorized or sent merely by opening these offline tools.
