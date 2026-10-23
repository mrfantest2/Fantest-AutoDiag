# Workspace checkpoint — 24 October 2026
Fantest AutoDiag 0.2.0-workspace, applicationId win.fantest.autodiag, versionCode2.
Compiled code commit: 5bc49e1a41de8b2bded6b9f6b3f5882bb246cfc4.
Published branch: https://github.com/mrfantest2/Fantest-AutoDiag/tree/feature/adaptive-workspace
Approved mockups/design: https://github.com/mrfantest2/Fantest-AutoDiag/blob/feature/adaptive-workspace/docs/design/APP-VISUAL-DIRECTION.md
## Fixed
System Back now returns Connection/Resources/About to Garage on modern Android. Failure reproduced on S25 Android17 before fix, then passed on S25 and Deck Android13 after fix.
Native dark/cyan shell uses compact bottom navigation and wide sidebar/two-column Garage. Profile preference keys and original scanner engine retained. Stage1 shell destinations are Garage, Connection, Resources, About. Integrated Scan/Live/Reports redesign remains subsequent scope.
## Verified
Clean committed code matched the published branch code checkpoint before build.
Full JVM suites: {"tests": 121, "errors": 0, "failures": 0, "skipped": 0} across 14 suites.
APK v2 signature verified (debug-signed engineering preview).
Installed and launched on Steam Deck and Samsung SM-S938B.
13 workspace checks passed on EACH device: tabs, system Back, profile dialog/cancel, Chinese resource chooser/back, original scanner launch, bridge launch and return.
S25 foreground scanner/bridge verified from resumed Activity records. Initial harness needed to dismiss its native notification prompt; this was a test-harness issue, not a product failure.
Deck 1.5 font-scale reflow checked; all four navigation targets at least48px at160dpi and within screen. Original font_scale1.0 restored.
Screenshots inspected for the compact phone and wide Deck layouts; visible text/panel alignment had no observed material defect. Offscreen cards are reachable by scrolling.
## Performance evidence and open checks
Short Deck navigation sample: 123 rendered frames, 7 janky (5.69%), p50 5ms, p95 20ms, p99 200ms; GPU p99 5ms. Startup/navigation outliers remain for targeted profiling. This small sample is not a sustained performance benchmark.
Untested: profile edit/save validation, every inherited scanner menu, physical tablet portrait, RTL, all accessibility modes and sustained live-chart performance.
No live vehicle read/write, enhanced manufacturer diagnostics, coding or flashing verified or added. Adapter model/ELM transport remains unresolved.
MASTER-PC's shared ADB session dropped during QA. Dedicated ADB port5047 restored stable verification without resetting device settings.
No scheduler, quota gate or local Sol/Medium AI workload was launched/validated; inherited GitHub Actions remain disabled.
## Source and installation
Complete corresponding source including pinned plugin is in the source ZIP. Original GPL-3.0 LICENSE retained. No signing keys, local SDK paths or caches included.
Java21, Android SDK36; configure local.properties sdk.dir then run gradlew.bat :library:test :androbd:testDebugUnitTest :androbd:assembleDebug.
Install APK as an update to win.fantest.autodiag. Existing scanner/bridge packages are separate.

## Actual device screenshots
These are installed-app screenshots, distinct from the concept mockups.

![Steam Deck workspace](images/deck-workspace.png)

![S25 workspace](images/s25-workspace.png)
