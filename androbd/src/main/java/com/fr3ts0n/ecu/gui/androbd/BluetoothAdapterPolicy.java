package com.fr3ts0n.ecu.gui.androbd;

import android.bluetooth.BluetoothProfile;
import android.bluetooth.BluetoothGattCharacteristic;

import com.fr3ts0n.ecu.prot.obd.ObdProt;

import java.util.Locale;
import java.util.UUID;

/** Shared policy for adapter hints, retries and the read-only scanner surface. */
final class BluetoothAdapterPolicy {
    static final long CONNECT_TIMEOUT_MS = 15_000L;
    static final int MAX_RETRIES = 2;

    private static final String[] BLE_SERIAL_SERVICES = {
            "0000ffe0-0000-1000-8000-00805f9b34fb",
            "000018f0-0000-1000-8000-00805f9b34fb",
            "0000fff0-0000-1000-8000-00805f9b34fb",
            "6e400001-b5a3-f393-e0a9-e50e24dcca9e",
            "49535343-fe7d-4ae5-8fa9-9fafd205e455",
            "0000fefb-0000-1000-8000-00805f9b34fb"
    };

    private BluetoothAdapterPolicy() {}

    static boolean isSafeService(int service) {
        switch (service) {
            case ObdProt.OBD_SVC_DATA:
            case ObdProt.OBD_SVC_FREEZEFRAME:
            case ObdProt.OBD_SVC_READ_CODES:
            case ObdProt.OBD_SVC_O2_RESULT:
            case ObdProt.OBD_SVC_MON_RESULT:
            case ObdProt.OBD_SVC_PENDINGCODES:
            case ObdProt.OBD_SVC_VEH_INFO:
            case ObdProt.OBD_SVC_PERMACODES:
                return true;
            case ObdProt.OBD_SVC_NONE:
            case ObdProt.OBD_SVC_CLEAR_CODES:
            case ObdProt.OBD_SVC_CTRL_MODE:
            default:
                return false;
        }
    }

    static int gattWriteType(int properties) {
        if ((properties & BluetoothGattCharacteristic.PROPERTY_WRITE) != 0) return BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT;
        if ((properties & BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) return BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE;
        return -1;
    }

    static boolean shouldRefreshScanRows(long lastRefreshMs, long nowMs) {
        return nowMs - lastRefreshMs >= 500L;
    }

    static boolean shouldRetry(int retryIndex) {
        return retryIndex >= 0 && retryIndex < MAX_RETRIES;
    }

    static long retryDelayMs(int retryIndex) {
        if (retryIndex == 0) return 500L;
        if (retryIndex == 1) return 1500L;
        return -1L;
    }

    /** Product-name match is a discovery hint, never proof of compatibility. */
    static boolean looksLikeObdAdapter(String name) {
        if (name == null) return false;
        String value = name.toLowerCase(Locale.ROOT);
        return value.contains("elm327") || value.contains("obdii") || value.contains("obd2")
                || value.contains("stn") || value.contains("vlink") || value.contains("veepeak")
                || value.contains("vgate") || value.contains("carista");
    }

    static String candidateLabel(String name) {
        return looksLikeObdAdapter(name) ? "OBD-like name · unverified" : "Unverified Bluetooth device";
    }

    static boolean isKnownBleSerialService(UUID service) {
        if (service == null) return false;
        for (String value : BLE_SERIAL_SERVICES) {
            if (UUID.fromString(value).equals(service)) return true;
        }
        return false;
    }

    /**
     * GATT disconnect error means reconnecting is user initiated. BluetoothGattState values are
     * mapped to stable app labels here so the UI does not infer an ECU connection from radio state.
     */
    static String gattStateLabel(int state) {
        if (state == BluetoothProfile.STATE_CONNECTED) return "Bluetooth link connected · checking serial profile";
        if (state == BluetoothProfile.STATE_CONNECTING) return "Connecting to Bluetooth adapter…";
        if (state == BluetoothProfile.STATE_DISCONNECTING) return "Disconnecting…";
        return "Bluetooth disconnected";
    }
}
