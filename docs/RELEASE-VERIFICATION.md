# Fantest AutoDiag 0.1.0-core
23 October 2026. Engineering preview; GPL-3.0, based on AndrOBD V2.7.10.
## Build
Install Java21 and Android SDK36/build-tools36.0.0. Set JAVA_HOME and ANDROID_HOME; create local.properties with sdk.dir pointing to your local SDK. From the source root run:
gradlew.bat :library:test :androbd:testDebugUnitTest :androbd:assembleDebug --console=plain --max-workers=2
Linux: chmod +x gradlew; ./gradlew with the same arguments.
The archive contains the full plugin submodule source. No private signing material included. Gradle and SDK dependencies require network access on a fresh machine.
Upstream main commit: 8c1e094700b70ed090fd544984a6bba8acfc382b
Plugin submodule commit: 3bbf743c0e55fa7ebd84097f889a49d0a1619797
## Verified checkpoints
Baseline and modified builds succeeded. Final test totals: {"tests": 121, "failures": 0, "errors": 0, "skipped": 0}.
Package win.fantest.autodiag versionCode1/versionName0.1.0-core. Separate from AndrOBD and Fantest OBD Bridge.
APK signature verified with apksigner. This is a debug-signed engineering preview.
Steam Deck Android13: installation, vehicle profile dialog and navigation to original scanner UI passed. No invented vehicle profile was saved.
Android15+ launcher system-bar insets fixed and independently reviewed; runtime S25 appearance not verified.
S25: new scanner not installed; ADB endpoint offline. Existing bridge installation is separate and does not establish scanner support.
## Functional scope and limits
Inherited AndrOBD standard OBD engine: live data/graphs, DTC reading, freeze-frame/readiness/vehicle information, recording/replay, standard code clearing and vehicle-advertised OBD controls.
No live vehicle reads, clearing, control tests, service resets, coding or flashing executed in this work.
Manufacturer-specific ABS/SRS/body/EV support, adaptations, immobiliser functions and firmware programming are not implemented. Brand profiles are metadata only.
Original TOPDON model unknown. USB interface claim/restoration worked, but ATI produced zero bytes at four baud rates. The bridge stays closed without an ELM identity; a USB claim is not proof of scanner compatibility.
Read docs/RESOURCE-REVIEW.md for primary resources and integration status. This is a curated review, not all Internet resources.
## Installation and rollback
Install APK as a separate app; keep existing scanners/configurations. Remove only win.fantest.autodiag to roll back; uninstall removes this app's local profiles/logs.
No kernel/module/configuration modifications are needed for this scanner.
Before any future write, establish the exact adapter, vehicle/model/year/ECU, supported protocol, and validate reads on powered hardware. No universal write or compatibility claim.
