# Steam Deck integrated USB checkpoint — 24 October 2026

Version0.3.0-integrated, versionCode3, package win.fantest.autodiag. Compiled code dedc26d30345bbd0b124e853da9651751b8b1817; clean MASTER-PC checkout fast-forwarded from the published GitHub branch before build. APK SHA256: BF57A1A92B0C7CF91E1CCEE694BF6CA24D6E8631571E61ECF8C949980CA8F84F. APK signature verified; JNI restoration libraries included for x86_64 and arm64-v8a.

## Scope and changes

Current target is Steam Deck BlissOS Android13 only, per user instruction. S25 work paused. USB diagnostics/service/JNI now live inside the AutoDiag APK; Connection opens the internal activity. Existing engine, applicationId, signing identity and profile preference keys retained. Garage typography, cyan vehicle graphic, full-height sidebar and USB presence labels refined. Presence refreshes on resume and USB attachment/removal; physical hotplug refresh still needs a device test. No configuration reset or uninstall performed.

## Verified

- Gradle library:test, androbd:testDebugUnitTest, androbd:assembleDebug succeeded:124tests,0failures,0errors,0skips. A compile typo in the initial integration was fixed before deployment.
- Installed as an update on Deck.13/13 UI checks passed on the final code: Garage, Connection/Resources/About and Back paths, internal USB activity, tools, no automatic USB ownership, correct adapter enumeration and return paths.
- Native screenshots inspected: text/panel alignment had no observed material defect at1280x800. Offscreen content remains scrollable. Gallery below shows actual device captures.
- Font scale1.5 reflow switched Garage to compact navigation; four targets >=48px and within screen. Original font_scale1.0 restored. USB screen at1.5 and every inherited scanner control remain untested.
- System USB permission explicitly granted to AutoDiag, followed by Check access only. No adapter identity or vehicle request sent.
- Original driver cdc_acm observed before test. Control nonforced claim=false; control forced claim=true; data claim=true. PASS: both interfaces claimed; zero control/bulk payload sent. Releases both true; driver restore verified=true; data driver bound=true; session closed. Independent sysfs readlinks of1-1.4:1.0 and1-1.4:1.1 both pointed to cdc_acm afterward.

## Remaining verification

ELM identity and the exact TOPDON model remain unresolved. USB access success does not verify serial protocol, live vehicle, or third-party scanner compatibility. The loopback scanner endpoint remains gated by valid ELM identity; no endpoint session was tested. No live vehicle write, coding or flashing performed. Chinese/global brand profiles remain metadata rather than validated manufacturer coverage.

The0.2 short navigation sample recorded7/123janky frames(5.69%); sustained rendering smoothness and charts remain unverified. No scheduler cycle or AI launch performed:90%quota gate, overlap lock, Sol/Medium and runner handoff all remain unverified. GitHub Actions remain disabled.

APK, complete corresponding GPL3 source including pinned plugin, checksums, logs, UI results and screenshots copied to Deck Downloads/Fantest-AutoDiag-0.3.0-integrated. Existing0.2 files preserved. Debug-signed engineering preview. Build requires Java21, AndroidSDK36, NDK27.2.12479018.

![Steam Deck Garage](images/deck-integrated-garage.png)

![Built-in USB tools](images/deck-integrated-usb.png)
