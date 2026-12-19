# Fantest TOPDON USB compatibility checkpoint CP001
Diagnostic Android 13 x86_64 build. Installed package: win.fantest.topdonbridge. App label: Fantest TOPDON Bridge CP001.
APK SHA-256: 237c3ba9579fb2870ab10264f4da421ca09dff686ddf3e17190cea61251bca72
Build/test source is included. build.sh uses the Android SDK/NDK locations on friend-agentbox; adjust paths on other systems. Uses a local debug signing certificate, not a Play release.
## Verified on real Steam Deck
Valve Jupiter Android 13 kernel 6.1.112-gloria-xanmod1, RDC 07e4c70c-d03a-4333-ac2d-1c58c79dc403.
Target 1A86:55D3, serial 5A4C032262, USB 1-1.4, /dev/ttyACM1.
Control interface 0 and data interface 1 were bound to cdc_acm. Non-forced claim failed; forced control and data claim succeeded.
Five-second passive test: 0 bytes received, no serial payload or line-coding changes.
ATI identification at 38400,115200,9600,57600: line-coding GET/SET returned 7 bytes, bulk OUT returned 4 bytes for ATI CR. No identification data returned within 2.5s.
Each probe restored saved line coding (SET returned7), released both claims and both cdc_acm sysfs driver bindings were externally verified after the session.
No ELM identity established. TCP bridge deliberately stayed closed.
## Safety / limitations
No global driver blacklist, root, SELinux changes, startup hooks, firmware writes or vehicle-control requests. Existing inspector was retained.
Loopback endpoint only: 127.0.0.1:35000. One client, 5-minute session. Refuses to start the endpoint without an actual ELM327/STN/OBDLink identity.
The command allowlist is intentionally limited; arbitrary serial/binary commands, DTC clearing mode04 and control mode08 are rejected. Some scanner initialization commands are not supported in this diagnostic build. This is not universal scanner compatibility.
DTR/RTS were not changed. USB serial presence and accepted OUT transfers do not prove an ELM adapter, powered OBD transceiver or live vehicle connection.
Saved line coding SET success is verified, but a post-restore GET byte comparison has not been implemented; do not claim byte-for-byte readback verification.
Graceful stop/normal session cleanup was verified. Forced process death, unplug/replug and reboot recovery have not been tested; no auto-start is configured.
Native helper attempts driver reconnection if needed; in observed sessions Android restored the driver on normal release/close. Final sysfs checks, rather than the app's symlink-only boolean, establish cdc_acm restoration.
## Concurrent-build observation
The first package win.fantest.obdbridge was replaced by another build six seconds after installation (installed SHA256 92cd774ca0feb47fd59d5f2c151da25c46838e9bd9ebfe9207b339b3eba1ad0a). This work moved to win.fantest.topdonbridge and left that other package untouched.
## Third-party test
AndrOBD 2.7.10 downloaded from https://f-droid.org/repo/com.fr3ts0n.ecu.gui.androbd_20710.apk and installed. SHA256 71d3cecd69b644da81682d95fd0030caad4ce90227859236486250d885f2d67e.
First launch defaulted to DEMO. Simulated ECU results are explicitly excluded.
Actual scanner handshake, ECU data, DTC and cross-app compatibility are NOT verified because no genuine ELM response was obtained.
## Next evidence needed
Exact TOPDON model and its documented USB protocol; whether the adapter's OBD side is connected to a powered vehicle/bench supply. If manufacturer confirms ELM, retry with documented baud and serial handshake. Otherwise a documented model-specific protocol/SDK translator is needed; a raw USB-to-TCP bridge cannot convert a proprietary protocol into ELM by itself.

## Final third-party checkpoint (2026-10-23 19:45 GST / 15:45 UTC)
AndrOBD NETWORK configured for 127.0.0.1:35000. Real scanner log: Connecting to 127.0.0.1 port 35000; connect failed ECONNREFUSED. This verifies the configured scanner reaches the intended endpoint and the endpoint fails closed without ELM identification. It is NOT a successful adapter/scanner handshake.
Final installed APK hash matched source artifact. No bridge service active; both TOPDON interfaces cdc_acm and ttyACM1 present. App brought to foreground without starting a session.
