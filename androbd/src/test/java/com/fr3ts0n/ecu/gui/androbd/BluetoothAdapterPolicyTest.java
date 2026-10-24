package com.fr3ts0n.ecu.gui.androbd;

import com.fr3ts0n.ecu.prot.obd.ObdProt;
import org.junit.Test;

import java.util.UUID;

import static org.junit.Assert.*;

public class BluetoothAdapterPolicyTest {
    @Test public void allowsOnlyReadOnlyScannerServices() {
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_DATA));
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_FREEZEFRAME));
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_READ_CODES));
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_VEH_INFO));
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_PENDINGCODES));
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_PERMACODES));
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_O2_RESULT));
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_MON_RESULT));
        assertFalse(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_CLEAR_CODES));
        assertFalse(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_CTRL_MODE));
    }

    // CaracalTech Motors (caracaltechmotors.com) 2026-10-25: wire-level read-only policy shared by all transports.
    @Test public void wirePolicyAllowsReadsOnly() {
        for (String ok : new String[]{"0100", "010C1", "03", "0902", "0A", "2101", "21F1", "22F190", "190209",
                                      "1A90", "12", "13", "1700", "1800FF00"})
            assertTrue(ok, BluetoothAdapterPolicy.isSafeRequest(ok));
        for (String bad : new String[]{"1001", "1003", "1083", "3E00", "3E80", "22F19", "04", "0801", "1002", "1082", "10", "1101", "14FFFFFF", "2701", "2801",
                                       "2C0101", "2E123400", "2F010103", "301F0080", "31010001", "3401", "3601",
                                       "3701", "3B01", "3D", "8502", "87", "", "0", "XY", null})
            assertFalse(String.valueOf(bad), BluetoothAdapterPolicy.isSafeRequest(bad));
    }

    @Test public void retryIsBoundedAndBacksOff() {
        assertEquals(500L, BluetoothAdapterPolicy.retryDelayMs(0));
        assertEquals(1500L, BluetoothAdapterPolicy.retryDelayMs(1));
        assertEquals(-1L, BluetoothAdapterPolicy.retryDelayMs(2));
        assertFalse(BluetoothAdapterPolicy.shouldRetry(2));
        assertTrue(BluetoothAdapterPolicy.shouldRetry(0));
    }

    @Test public void candidateNameIsOnlyAUiHint() {
        assertTrue(BluetoothAdapterPolicy.looksLikeObdAdapter("OBDII"));
        assertTrue(BluetoothAdapterPolicy.looksLikeObdAdapter("Veepeak BLE"));
        assertFalse(BluetoothAdapterPolicy.looksLikeObdAdapter("OBD scanner"));
        assertFalse(BluetoothAdapterPolicy.looksLikeObdAdapter(null));
        assertEquals("OBD-like name · unverified", BluetoothAdapterPolicy.candidateLabel("ELM327 v2"));
    }

    @Test public void recognizesOnlySerialBleServiceHints() {
        assertTrue(BluetoothAdapterPolicy.isKnownBleSerialService(
                UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e")));
        assertTrue(BluetoothAdapterPolicy.isKnownBleSerialService(
                UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb")));
        assertFalse(BluetoothAdapterPolicy.isKnownBleSerialService(
                UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")));
        assertFalse(BluetoothAdapterPolicy.isKnownBleSerialService(null));
    }

    @Test public void gattStateIsNotVehicleState() {
        assertEquals("Bluetooth link connected · checking serial profile",
                BluetoothAdapterPolicy.gattStateLabel(android.bluetooth.BluetoothProfile.STATE_CONNECTED));
        assertEquals("Bluetooth disconnected",
                BluetoothAdapterPolicy.gattStateLabel(android.bluetooth.BluetoothProfile.STATE_DISCONNECTED));
    }
    @org.junit.Test public void choosesGattWriteModeFromActualCharacteristicProperties() {
        assertEquals(2, BluetoothAdapterPolicy.gattWriteType(8));
        assertEquals(1, BluetoothAdapterPolicy.gattWriteType(4));
        assertEquals(2, BluetoothAdapterPolicy.gattWriteType(12));
        assertEquals(-1, BluetoothAdapterPolicy.gattWriteType(16));
    }
    @org.junit.Test public void coalescesRepeatedBleSignalUpdates() {
        assertFalse(BluetoothAdapterPolicy.shouldRefreshScanRows(1000, 1001));
        assertFalse(BluetoothAdapterPolicy.shouldRefreshScanRows(1000, 1499));
        assertTrue(BluetoothAdapterPolicy.shouldRefreshScanRows(1000, 1500));
        assertTrue(BluetoothAdapterPolicy.shouldRefreshScanRows(1000, 2000));
    }
}
