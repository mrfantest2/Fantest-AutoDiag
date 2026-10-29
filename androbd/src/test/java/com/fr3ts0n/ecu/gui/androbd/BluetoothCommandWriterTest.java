package com.fr3ts0n.ecu.gui.androbd;
import com.fr3ts0n.prot.TelegramWriter;
import org.junit.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;
public class BluetoothCommandWriterTest {
    private static final class RecordingWriter implements TelegramWriter {
        final List<String> sent = new ArrayList<>();
        public int writeTelegram(char[] value) { return writeTelegram(value, 0, null); }
        public int writeTelegram(char[] value, int type, Object id) { sent.add(new String(value)); return value.length; }
    }
    @Test public void unknownAdapterReceivesIdentificationOnly() {
        BluetoothIdentityGate gate = new BluetoothIdentityGate();
        RecordingWriter serial = new RecordingWriter();
        BluetoothCommandWriter writer = new BluetoothCommandWriter(gate, serial);
        assertEquals(0, writer.writeTelegram("0100".toCharArray()));
        assertEquals(3, writer.writeTelegram("ATZ".toCharArray()));
        gate.onResponse("Generic UART"); gate.onResponse(">");
        assertEquals(0, writer.writeTelegram("0902".toCharArray()));
        assertEquals(List.of("ATZ"), serial.sent);
    }
    @Test public void verifiedAdapterReceivesReadOnlyVehicleCommands() {
        BluetoothIdentityGate gate = new BluetoothIdentityGate();
        RecordingWriter serial = new RecordingWriter();
        BluetoothCommandWriter writer = new BluetoothCommandWriter(gate, serial);
        writer.writeTelegram("ATI".toCharArray()); gate.onResponse("STN1110v5.6");
        for (String value : new String[]{"ATE0", "ATL0", "ATS0", "ATSP0", "0100", "010C", "03", "07", "0902", "0A"})
            assertEquals(value.length(), writer.writeTelegram(value.toCharArray()));
        assertTrue(serial.sent.contains("0902"));
    }
    @Test public void writesControlCodingAndInjectedCommandsNeverReachTransport() {
        BluetoothIdentityGate gate = new BluetoothIdentityGate();
        RecordingWriter serial = new RecordingWriter();
        BluetoothCommandWriter writer = new BluetoothCommandWriter(gate, serial);
        writer.writeTelegram("ATI".toCharArray()); gate.onResponse("ELM327v1.5");
        for (String value : new String[]{"1001", "1003", "1083", "3E00", "3E80", "22F19", "04", "0801", "2E123400", "31010001", "2701", "1101", "0100\r04", "ATWM1234", "XYZ"})
            assertEquals(value, 0, writer.writeTelegram(value.toCharArray()));
        assertEquals(List.of("ATI"), serial.sent);
    }
    // CaracalTech Motors (caracaltechmotors.com) 2026-10-25: manufacturer READ services pass; FANTEST strict integration blocks session/keepalive commands.
    @Test public void verifiedAdapterReceivesManufacturerReadServices() {
        BluetoothIdentityGate gate = new BluetoothIdentityGate();
        RecordingWriter serial = new RecordingWriter();
        BluetoothCommandWriter writer = new BluetoothCommandWriter(gate, serial);
        writer.writeTelegram("ATI".toCharArray()); gate.onResponse("ELM327v1.5");
        for (String value : new String[]{"21F1", "2101", "2144", "22F190", "1902FF", "1A90", "1800FF00",
                                         "ATSH7E0"})
            assertEquals(value, value.length(), writer.writeTelegram(value.toCharArray()));
        for (String value : new String[]{"1001", "1003", "1083", "3E00", "3E80", "22F19", "1002", "1082", "10", "1401", "2EF19011", "2F010103", "301F0080",
                                         "3101FF00", "3401", "3601", "2C01", "2801", "8502", "3B01"})
            assertEquals(value, 0, writer.writeTelegram(value.toCharArray()));
    }

    @Test public void reconnectRequiresFreshAdapterIdentity() {
        BluetoothIdentityGate gate = new BluetoothIdentityGate();
        RecordingWriter serial = new RecordingWriter();
        BluetoothCommandWriter writer = new BluetoothCommandWriter(gate, serial);
        writer.writeTelegram("ATI".toCharArray()); gate.onResponse("ELM327v2.1");
        assertEquals(4, writer.writeTelegram("0100".toCharArray()));
        gate.reset();
        assertEquals(0, writer.writeTelegram("0100".toCharArray()));
        writer.writeTelegram("ATZ".toCharArray()); gate.onResponse("ELM327v1.5");
        assertEquals(4, writer.writeTelegram("0100".toCharArray()));
    }
}
