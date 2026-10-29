# Scanner workspace checkpoint — 24 October 2026

**Artifact:** Fantest AutoDiag 0.5.1-scanner-safety, Android package `win.fantest.autodiag`, versionCode 6, BlissOS Android 13 / Steam Deck only.
**Source:** private repository `mrfantest2/Fantest-AutoDiag`, branch `feature/adaptive-workspace`, source HEAD `dda5cfcfdf7a1ca4eb35f12929108d2272680f4d`, tree `5d1a939685e07e0d46ece9d224111350761f8c6d`. Build checkout was exactly at this commit and clean (`git status --short --branch` reported only the branch).

## Implemented

The adaptive Garage workspace has Garage, Scan, Live data, Fault codes, Reports, Connection, Resources and About destinations. The Scan page has an explicit no-session state and Connect adapter / Live data / Read fault codes actions. Live/fault scanner destinations use the existing AndrOBD OBD services only after a connection. Reports opens the original saved-session flow. The workspace does not fabricate vehicle data.

A regression fix prevents a clean first launch from silently using DEMO when the user enters the scanner. When there is no saved communication-medium preference, scanner destinations select Bluetooth in memory only; they do not save a preference. Explicit Demo, USB or other saved settings are retained. Reports remains available offline. Added route-policy coverage.

## Build and Deck checkpoint

- Android Gradle build completed successfully from exact published HEAD; APK signature verified with the debug signing certificate.
- Unit tests: 134 passed, 0 failed, 0 errors, 0 skipped across the library and app test suites.
- Installed on Steam Deck and verified package version `0.5.1-scanner-safety`, versionCode 6.
- APK SHA-256: `F9E57A02F392633E12286025E7D09091403030C096A398071A2B5DDECD64B37A`.
- Deck UI hierarchy at 1280x800: Garage and Connection page content bounds fit the app viewport; nav buttons are enabled and >=48dp. Connection buttons for opening scanner, Bluetooth adapters, and built-in USB are enabled. Scan page explicitly says no vehicle session is active. Reports page labels saved-session review and confirms it stores no vehicle data until a recording is saved.
- Bluetooth settings on the Deck: radio ON, `com.android.bluetooth` enabled; app Bluetooth screen showed 0 paired devices and “Vehicle connection: not established.” BLE selector opened `BleDeviceListActivity`. No adapter selected.
- App startup path from Scan did not enter DEMO after the regression fix. Existing saved communication settings and Bluetooth pairing data were not cleared or modified.

## Limits and safety

No powered TOPDON or other OBD adapter was paired to the app during this checkpoint, and no vehicle/ECU session was established. Thus no live PID, DTC, VIN, report data, Bluetooth adapter identification, or third-party scanner compatibility is verified by this checkpoint. Earlier USB enumeration/interface claim and restoration evidence is in the 0.3 checkpoint; USB enumeration alone did not return an ELM identity at tested baud rates. Current device check did not select the USB scanner route or transmit vehicle commands. No writes, code clearing, coding, flashing or adaptations were run.

During prior Deck recovery the Android Bluetooth package had become disabled (enabled=2); this checkpoint found it enabled=1 and the radio ON. Recovery used temporary ADB root followed by `adb unroot`, and restarted the service without clearing Bluetooth storage. The cause of the OS package disable regression is unknown. Current pairing list was empty. ADB returned to shell uid 2000. This system recovery is recorded as an OS-level observation, not attributed to the app.

Not performed: scheduled cycle/quota check, overlap-lock validation, external Sol/Medium invocation or local runner handoff. No scheduled AI work was launched. Steam Deck is the only QA hardware target. The PR remains draft; no merge or release was performed.

## Follow-up

Pair a confirmed ELM327-compatible adapter, capture its exact model/firmware and transport, then verify adapter identity and standard OBD read-only responses against a powered vehicle. Before that evidence, keep brand-specific, Chinese manufacturer, enhanced-module, coding and write claims marked unsupported/unverified. Diagnose why BlissOS disables the Bluetooth package if the regression recurs. Continue UI/performance checks on Deck after device session data becomes available.

