package com.fr3ts0n.ecu.gui.androbd;

import android.bluetooth.BluetoothProfile;
import android.bluetooth.BluetoothGattCharacteristic;

import com.fr3ts0n.ecu.prot.obd.ObdProt;

import java.util.Locale;
import java.util.UUID;

/**
 * Shared policy for adapter hints, retries and the read-only scanner surface.
 *
 * Modified 2026-10-25 by CaracalTech Motors (caracaltechmotors.com): added isSafeRequest(), the
 * wire-level read-only check now shared by every transport (Classic, BLE, USB serial, Wi-Fi).
 */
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

    /**
     * Wire-level read-only check for one raw hex request (spaces already removed).
     * Standard OBD modes go through isSafeService(). Manufacturer data reads are permitted after adapter identity verification;
     * application support and vehicle compatibility remain separate checks (e.g. Hyundai 21 F1,
     * Toyota 21 01 / 21 44, UDS 22 F190 VIN):
     *   0x12/0x13/0x17/0x18 KWP freeze-frame and DTC reads, 0x19 UDS ReadDTCInformation,
     *   0x1A KWP ReadEcuIdentification, 0x21 KWP ReadDataByLocalIdentifier,
     *   0x22 UDS ReadDataByIdentifier.
     *   FANTEST integration keeps 0x10 session control and 0x3E keepalive blocked in strict mode.
     * Everything else stays blocked: 04 08 11 14 27 28 2C 2E 2F 30 31 34-37 3B 3D 85 87 ...
     */
    static boolean isSafeRequest(String hex) {
        if (hex == null || hex.length() < 2 || !hex.matches("[0-9A-Fa-f]+")) return false;
        int service = Integer.parseInt(hex.substring(0, 2), 16);
        if (isSafeService(service)) return true;
        if ((hex.length() & 1) != 0) return false;
        switch (service) {
            case 0x12: case 0x13: case 0x17: case 0x18: case 0x19: case 0x1A:
            return true;
            case 0x21: return hex.length() >= 4;
            case 0x22: return hex.length() >= 6 && (hex.length()-2)%4==0;
            // FANTEST integration: session changes (10) and keepalive (3E) are not reads.
            case 0x10: case 0x3E: return false;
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
