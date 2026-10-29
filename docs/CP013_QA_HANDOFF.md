> Superseded for current deployment status by [CP013 0.9.1 acceptance](CP013_091_ACCEPTANCE.md). The 0.9.0 checkpoint below is retained as historical evidence.

# CP013 — CaracalTech integration and offline CAN analysis handoff

## Status: PARTIAL — hardware acceptance remains open

Application: `win.fantest.autodiag`, version `0.9.0-cp013-offline-analysis`, versionCode 13.
Application build commit: `997146c462ed7e2a5c43fd2260e6052792931859`.
Subsequent commits modify Android instrumentation only.
Plugin: `3bbf743c0e55fa7ebd84097f889a49d0a1619797`.
PR #1 remains draft; main is unchanged. Existing CP010 and separate CP012 diagnostic application and archives are preserved.

## Delivered implementation

- USB and Wi-Fi apply adapter identity and command guards, including the final USB public byte write boundary.
- Manufacturer data reads are available after ELM/STN identity verification; malformed enhanced hex requests are rejected.
- Strict read-only profile blocks diagnostic session control (10) and tester-present (3E), in addition to clearing, programming, control, security access and writes. This intentionally narrows the submitted patch proposal. See NOTICE-FANTEST-INTEGRATION.md.
- DBC Motorola start-bit decoding corrected.
- Engineering probe declarations and Java implementations moved into debug source; absent from release DEX. Dependency overlay permission removed from merged release manifest.
- Native ABI packaging includes arm64-v8a, x86_64 and armeabi-v7a. No 32-bit physical-device installation was tested.
- Persistent bounded external CAN CSV recordings, session history, per-recording observation labels and per-pair drafts.
- Explicit baseline/labeled recording selection, changed-byte candidate ranking and CSV/JSON document export.
- Candidate scores are heuristic rankings, not probabilities, decoded physical units or verified vehicle signals. Imported data is external/unverified.
- CAN Listener capture remains disabled for unverified TOPDON raw-CAN capability. No hardware capture is simulated as real.
- Scanner navigation exposes Scanner, CAN Listener and Signal Finder. The existing dark/cyan native dashboard uses received or explicitly simulated samples; read-only protections remain visible.

## Verification

| Check | Verified result |
|---|---|
| Submitted patch SHA-256 | 226db9a49e3fef3b859eec5c3ca202691004c72d6afb40e41fefab76e19f4bf7 |
| Unmodified Caracal patch in isolated review worktree | Applies; 178 JVM tests pass; debug/release assemble |
| Integrated exact GitHub application source | Clean checkout; 188 JVM tests; zero failures/errors |
| Debug, release and Android-test builds | PASS |
| 64-bit ELF alignment and APK zip alignment | PASS; 0 failures; zipalign -P16 exit 0 |
| Preserved signing certificate | a3c5765d65e8a763a0c165c78e7a9bfad17f389275680fab086b02d3999434ca |
| Release engineering probe classes | All three absent from release DEX |
| Release overlay permission / exported probe declarations | Absent from inspected merged manifest |
| Steam Deck installation | PASS; in-place update; versionCode13 / 0.9.0-cp013-offline-analysis |
| Steam Deck USB boundary test | PASS with fake UsbSerialPort sink; identity required; controls/injection blocked |
| Steam Deck Wi-Fi boundary test | PASS with actual local loopback socket and simulated ELM identity |
| Steam Deck scanner test | PASS; navigation, repeated RPM samples, explicit simulation labels, save guard, simulation cleanup |
| CAN native picker end-to-end | NOT PASSED: first fixture outside visible Downloads grid; search harness adjusted; BlissOS autocomplete field handled; latest run interrupted by foreground change and skipped (-4) |
| CAN parser, persistence, decoder and ranking | Automated JVM tests pass; native picker import/export still requires acceptance |
| S25 | Exact APK copied to Download and checksum verified; installation NOT verified because authorized ADB target absent |
| Real USB/Wi-Fi/Bluetooth ELM/STN adapter and car | NOT TESTED in this checkpoint |
| TOPDON raw CAN / enhanced vehicle modules | UNVERIFIED |
| Rendering smoothness/frame-time | NOT measured; no smoothness claim |
| Scheduler quota, overlap lock and Sol/Medium handoff | No scheduler evidence supplied or validated in this checkpoint |

The CAN device runner printed OK despite an assumption skip; status -4 is explicitly not counted as a pass. Window logs show SmartDock HOME launches taking foreground. No keyboard, desktop, Bluetooth pairing or network settings were changed to force the test through.

## Device evidence and visual review

SteamDeck-CP013-evidence.zip contains transport/scanner instrumentation logs, CAN interruption result and app-only scanner screenshots/text. The scanner test still uses the historical cp010-qa directory name, but its screenshots were freshly overwritten by the CP013 test. Imported CAN UI screenshots were not produced because end-to-end import has not passed.

The reviewed 1280x800 landscape screenshot shows dark cards, cyan selection, four metric cards, chart, vehicle context and read-only panel with explicit SIMULATED DATA. This verifies that sampled screen only. It is not a pixel-identical implementation of the concept artwork, and complete touch/resize/accessibility and S25 visual acceptance remain open. Lower dashboard actions continue below the visible viewport.

## APK and rollback

CP013 APK SHA-256:
`5b9cc81843335b297aafea3e1aaeda8e0b9586b34dd6e17706448d7820a7e487`

Preserved CP010 rollback APK SHA-256:
`1c7a7485b7e97fd01784fa85aeade096b472a766f7ccda7eb799ecf810fdc8f9`

Rollback artifact is retained, but Android version downgrade may require explicit supported downgrade handling. Do not uninstall or clear app data to bypass version/signature protection. This checkpoint does not claim rollback execution.

MASTER artifact directory: C:\Projects\FantestAutoDiag-Artifacts\CP013-handoff.
Steam Deck verified APK: ~/autodiag-cp013/Fantest-AutoDiag-CP013.apk.
S25 verified APK: /sdcard/Download/Fantest-AutoDiag-CP013.apk.
Complete corresponding source ZIP includes the pinned plugin source, not merely the submodule placeholder. No signing private keys are included.

## Remaining acceptance

1. Restore an authorized S25 install connection or install the staged APK through Android's normal authorized installer; verify installed package/version and visuals.
2. Complete native CSV import, labels, candidate comparison and CSV/JSON export on an uninterrupted device UI. Preserve both test failure and final success evidence.
3. Test a real supported ELM/STN adapter on the first vehicle, with explicit connect and read actions. Do not infer all-brand/enhanced ECU support from generic OBD success.
4. TOPDON ATZ zero-response evidence does not establish ELM support; proprietary protocol work remains separate. Never label Bluetooth SPP pairing as vehicle diagnostic compatibility.
5. Complete portrait/landscape/resizing/touch-path and frame-time validation. Keep PR draft until acceptance criteria pass.

Ordinary atomic metadata replacement is implemented; power-loss durability has not been demonstrated.
