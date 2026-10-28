package com.fr3ts0n.ecu.gui.androbd;
import java.util.Locale;
/** Eligibility for explicit ELM identification. Names are hints, never verified protocol evidence. */
final class BluetoothProtocolPolicy {
    static final String UNAVAILABLE = "Protocol unknown / unsupported. Diagnostics, live telemetry and raw CAN are unavailable. Use the official TopScan application for this adapter.";
    private BluetoothProtocolPolicy() {}
    static boolean mayIdentify(String name, String address) {
        String value = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if ("38:D6:E0:05:F9:D4".equalsIgnoreCase(address)
                || value.contains("topdon") || value.contains("topscan") || value.contains("carpal")) return false;
        return BluetoothAdapterPolicy.looksLikeObdAdapter(name);
    }
}
