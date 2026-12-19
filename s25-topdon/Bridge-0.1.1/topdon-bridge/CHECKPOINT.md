# TOPDON Steam Deck checkpoint — 23 October 2026
## Result
Kernel ownership conflict confirmed and reversible USB claims verified. Independent diagnostic bridge v0.1.1 installed. Third-party scanner/ECU compatibility is NOT verified.
## Verified target
Valve Jupiter (Steam Deck), BlissOS Android 13, x86_64, kernel 6.1.112-gloria-xanmod1.
RDC device 07e4c70c-d03a-4333-ac2d-1c58c79dc403. Other online localhost is Samsung S25 and was not modified.
TOPDON-branded USB Single Serial: 1A86:55D3, serial 5A4C032262; sysfs 1-1.4; /dev/bus/usb/001/021 during tests; ttyACM1.
Interfaces 0 (CDC control class 02/02/01) and 1 (data class 0A), bound to cdc_acm. Data endpoints OUT 0x02, IN 0x82.
User confirms USB hub only; no vehicle connected. Exact TOPDON model remains unknown.
## Checkpoints
1. Read-only diagnostics completed first: sysfs, package versions, USB manager permissions, original Inspector report and logs. Original Inspector report used nonforced claim=false and therefore never ran a bulk read. Its summary of silence was not a protocol test.
2. Independent app win.fantest.obdbridge built with Android USB APIs plus native reconnect fallback. No Inspector update or data clear.
3. Live nonforced claim=false, forced claim=true, data claim=true. Claim-only run transmitted no application-level USB control/bulk payload. Release succeeded and cdc_acm/ttyACM1 returned.
4. ATI-only identity tests at 115200, 38400, 9600: no received bytes within 3 seconds each. Final build explicitly records 4/4 transmitted bytes for ATI at 9600. No DTR/RTS changes, initialization resets, firmware commands or vehicle queries sent.
5. Original CDC line coding 80 25 00 00 00 00 08 (9600 8N1) restored. Final build GET_LINE_CODING readback exactly matches saved bytes.
6. Guarded TCP start tested: identity not verified, server not opened. External localhost TCP test: ECONNREFUSED on 127.0.0.1:35000. No bridge service left running.
7. Final sysfs check: both interfaces cdc_acm; ttyACM0 and ttyACM1 present, original system:radio 0660 permissions. Inspector remains v2.3; bridge v0.1.1.
## Build and tests
Command-policy test was observed failing before implementation, then passed. 16 allowed and 17 denied cases exercise identity queries, ordinary read diagnostics, code-clear rejection, ECU writes, raw CAN/header commands, malformed input and injection.
APK signature verified v2 and v3.
Installed APK SHA-256: f453f3181ab6642d6734b2c747c5dd0eedb26442d3af20ff36a3d726295a9189
Build completed exit 0 with Java 8 obsolescence/deprecation warnings.
APK also copied to Steam Deck Download/Fantest-OBD-Bridge-0.1.1.apk.
## Scope and limitations
This is a signed, debuggable diagnostic build for this Steam Deck x86_64; it is not a general USB-to-ELM protocol translator. The USB VID/PID identifies the USB serial function, not TOPDON's diagnostic protocol or supported applications.
The loopback single-client transport is implemented but remains untested against real ELM hardware or third-party scanners because the identity gate never opened.
It intentionally denies code clearing, ECU writes, raw CAN headers, ATZ/ATWS and arbitrary commands. A scanner requiring denied initialization will not work with this milestone.
No scanner app is currently installed on this Deck. Do not describe Car Scanner, Torque or any other scanner as compatible.
No cdc_acm blacklist/unload, root changes, boot services, SELinux changes, broad tty permissions, adapter firmware update, pairing or account changes.
Normal cleanup restores serial settings and verifies kernel rebind. Native reconnect fallback was attempted on v0.1.0 and returned EBUSY because the driver had already rebound; v0.1.1 recognizes this state and avoids unnecessary reconnect. A killed process or USB removal may bypass cleanup and require replugging.
No claim that USB-only silence proves an incompatible/proprietary protocol. Power, model, protocol and control-line behavior are unresolved.
## Smallest next checkpoint
Read the exact TOPDON model from its label and obtain its official USB/VCI protocol documentation. Connect the diagnostic unit to its intended powered vehicle OBD port when parked, retaining the USB link only if supported by that model. Repeat identity diagnostics before installing/testing a model-appropriate third-party scanner.
If it is a TOPDON device whose USB port serves only updates/printing/power, a generic bridge cannot establish third-party live scanning without a documented diagnostic transport; do not flash or spoof compatibility.
## References
Android USB claim force parameter: https://developer.android.com/reference/android/hardware/usb/UsbDeviceConnection
Linux reconnect implementation reference: https://github.com/libusb/libusb/blob/master/libusb/os/linux_usbfs.c
Potential scanner TCP configuration (not verified here): https://www.carscanner.info/wifi/

