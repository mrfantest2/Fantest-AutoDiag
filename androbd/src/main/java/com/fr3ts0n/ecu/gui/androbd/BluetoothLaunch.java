package com.fr3ts0n.ecu.gui.androbd;
/** Explicit Bluetooth routes must never select USB, demo or a stored last device. */
final class BluetoothLaunch {
    static final String EXTRA_MEDIUM="win.fantest.autodiag.BLUETOOTH_MEDIUM";
    static String requestedMedium(String value) {
        return "BLUETOOTH".equals(value)||"BLE".equals(value)?value:null;
    }
}
