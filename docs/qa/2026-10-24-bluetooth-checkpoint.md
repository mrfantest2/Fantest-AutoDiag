# Bluetooth and USB checkpoint — 24 October 2026
Fantest AutoDiag0.4.0-bluetooth, versionCode4, win.fantest.autodiag. Deck Android13 only.
Compiled code e524056749bf534208b23ff56cb0edca672a7e3f; exact published GitHub code in clean checkout.131JVMtests pass. APK signature verified.38UIchecks across workspace/USB, unavailable Bluetooth, operational radio routes and denial handling. No vehicle commands sent; no Bluetooth device selected.
Connection > Bluetooth OBD adapters offers Classic paired ELM327 serial and supported BLE serial profiles. Explicit choices open native picker without modifying saved comm_medium or reconnecting last device. Opening Bluetooth screen does not scan/connect. USB diagnostics retained. Scanner reopen crash from numeric keys fixed with3regression tests; no profile reset. Radio no longer disabled by scanner exit.
Deck OS recovery: com.android.bluetooth was disabled(enabled=2), service disconnected. Temporary adb root restored package enabled=1; adb unroot verified uid2000. Restarted Bluetooth service without clearing storage; Manager and Adapter both ON. Existing pairing data not cleared; bonded list empty. Initial stale app state required restart. Initial BLE scan internal error3 resolved after service restart. BLE scan start and cancel checked; no live ELM or vehicle session verified.
Permission test denied Nearby devices and confirmed both system permissions false; previous granted permissions/user-set flags restored. Initial harness attempts used stale activity/permission state; fresh launch with cleared temporary test flags passed. Test fixture compilation error corrected before final build. Independent code review found no material issue; tests cover numeric/string selection behavior.
Unverified: actual powered Bluetooth OBD adapter link/ELM identity/live vehicle/third-party scanner interoperability; manufacturer coding/flashing; sustained performance. USB claim/restoration hardware evidence remains0.3 checkpoint; both cdc_acm bindings still present during0.4 checks. Chinese/global profiles remain metadata. No scheduled AI run launched; quota90%, scheduler overlap lock, Sol/Medium/runner handoff unverified. Inherited Actions disabled.
Full GPL3 corresponding source including pinned plugin included; Java21/SDK36/NDK27.2.12479018. No signing keys, SDK paths or caches. Existing0.2/0.3 packets preserved.

APK SHA256: `10EF724ECB17241167F5C3CF884EC5947438CA0FF19A2A8158ABA5B7288E3F80`.

![Bluetooth connection](images/deck-bluetooth-connection.png)

Legacy scanner/picker visuals still use the inherited engine theme; full Scan/Live/Reports redesign and sustained performance work remain subsequent scope.

![Classic picker](images/deck-bluetooth-classic.png)
