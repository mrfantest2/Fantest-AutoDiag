package com.fr3ts0n.ecu.gui.androbd;

import com.fr3ts0n.prot.TelegramWriter;

/** Last outbound boundary: identity first, then read-only diagnostic services. */
final class BluetoothCommandWriter implements TelegramWriter {
    private final BluetoothIdentityGate gate;
    private final TelegramWriter downstream;
    BluetoothCommandWriter(BluetoothIdentityGate gate, TelegramWriter downstream) {
        this.gate = gate;
        this.downstream = downstream;
    }
    @Override public int writeTelegram(char[] buffer) { return writeTelegram(buffer, 0, null); }
    @Override public int writeTelegram(char[] buffer, int type, Object id) {
        if (buffer == null || !gate.allowsCommand(new String(buffer))) return 0;
        return downstream.writeTelegram(buffer, type, id);
    }
}
