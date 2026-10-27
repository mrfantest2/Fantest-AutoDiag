# CP015 Retroid Pocket 2+ controller preview
Physical device verified through 10ZIG ADB: Retroid Pocket 2+, Android 9, 640x480, density 176, arm64/ARMv7. Retroid Pocket Controller exposes gamepad, D-pad, shoulders and axes.
Version 0.9.3-cp015-controller code 16 installed successfully using adb install -r; package unchanged. SHA256 fa92051c62a1150a1997472fc3e7fae5656494917c36df07a53f39c697f09a47 matched before installation.
Build and existing JVM regressions passed. Garage launch and version verified physically. ADB-injected GAMEPAD R1 switched Garage to Vehicle scan; B returned to Garage. These are injected events, not proof of physical button presses.
Implemented A/B confirm/back with configurable swap, L1/R1 page switching in Garage and CAN workspace, reduced small-screen gutters and controller configuration entry. Default Android focus navigation retained.
Remaining acceptance: physical D-pad/analog behavior, visible focus styling, all tabs and dialogs, remapping persistence, touch/scroll layout polish and screenshot visual review. Existing long Garage content remains scrollable. Full controller support is PARTIAL, not complete. No ECU or adapter commands sent.
Evidence on 10ZIG: /tmp/autodiag-rp2/autodiag-rp2.png; build log on MASTER-PC: C:\Projects\FantestAutoDiag-Artifacts\CP015-controller-build.log.
## Compact flow 0.9.4 / code 17
Installed and launched on physical RP2+. Reviewed actual 640x480 screenshot: one-line header, two-column dashboard, Connect/Scan/CAN Listener/Signal Finder visible without scrolling. Controller help moved into Settings; focused buttons use contrasting background. CAN shortcut opens workspace. Physical button and all-dialog coverage remain pending. Initial compile failure corrected; JVM tests and debug build passed before final spacing refinement; final debug rebuild passed. Evidence /tmp/autodiag-rp2/rp2-compact-final.png on 10ZIG.

