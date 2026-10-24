# CP007 — Controlled navigation performance follow-up
24 October 2026 (Asia/Dubai).

## Verified baseline
Published branch was clean at fc1fc4f6c9ce27c4a363deccebf2ee0104d09690.
MASTER-PC isolated code checkout was clean at 4001226b6b7bde45b452c4c5b51ebec3644944b0.
Steam Deck ADB was online; installed version remained 0.6.0-cp006-bluetooth / 7.
No app code, configuration, signing identity or installed APK was changed during this follow-up. The completed 153-test suite and CP006 discovery results were not unnecessarily repeated.

## Actual measurement
Opened Garage once, obtained current button bounds from UI Automator, reset only the application's gfxinfo counters, then performed six cycles of Scan → Reports → Garage (18 real input taps), with 400 ms between actions. No Activity recreation, rotation or Bluetooth discovery was requested during the measured interval.
Final hierarchy showed Your garage and No live session verified.

Application aggregate, PID 28287:
- 148 rendered frames.
- 4 janky frames (2.70%).
- CPU p50 5 ms; p90 6 ms; p95 6 ms; p99 40 ms.
- GPU p50 2 ms; p95 3 ms; p99 3 ms.
- 3 slow UI-thread frames; 0 slow issue-draw-command frames.
- Raw evidence: CP007_normal_navigation_gfxinfo.txt.
- MASTER-PC screenshot and UI bounds: C:\Projects\FantestAutoDiag-Artifacts\CP007-navigation-profile-20261024\final-ui.png and final-ui.xml.

The raw dump includes inactive window sections with zero frames and 4950 ms histogram values. Those empty histograms are not measured multi-second stalls. The application aggregate and its active window both report the same 148 frames; they must not be added together.

## Interpretation and limits
The earlier 11.62% sample included connection/discovery transitions. This controlled normal-navigation sample has fewer janky frames, but the workloads and sample sizes differ. It is not evidence of a code improvement and does not clear the remaining 40 ms tail, cold-start/rotation outliers or sustained live-chart performance.
No speculative UI rewrite or redundant APK rebuild was made from this sample.

## Remaining acceptance boundary
Actual Bluetooth OBD pairing, RFCOMM/GATT communication, VIN/DTC/PID reads, disconnect/reconnection, reports with real vehicle data and TOPDON/third-party compatibility still need a powered, authorized adapter and vehicle. No vehicle commands, new pairing or ECU writes were performed.
Read-only protections remain in the installed CP006 build. PR #1 remains draft; main and CP006 rollback/artifact packets are preserved.
