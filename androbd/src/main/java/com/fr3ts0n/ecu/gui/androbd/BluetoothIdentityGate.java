package com.fr3ts0n.ecu.gui.androbd;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Verifies adapter-reported ELM/STN identity after an explicit connection.
 *
 * Modified 2026-10-25 by CaracalTech Motors (caracaltechmotors.com): diagnostic requests are now
 * checked with BluetoothAdapterPolicy.isSafeRequest() (manufacturer data reads allowed; FANTEST strict integration
 * keeps DiagnosticSessionControl and TesterPresent blocked), and the gate is used by the USB serial and Wi-Fi transports as well.
 */
final class BluetoothIdentityGate {
    enum Result { PASS_THROUGH, WAIT, VERIFIED, REJECTED }

    private static final Pattern ELM = Pattern.compile("(?i)^ELM327(?:\\s*v[0-9]+(?:\\.[0-9]+)?[a-z]?)?$");
    private static final Pattern STN = Pattern.compile("(?i)^STN[0-9]{3,4}(?:\\s*v[0-9]+(?:\\.[0-9]+)?)?$");
    private boolean verificationPending = true;
    private boolean identificationAllowed = true;
    private String identity;

    synchronized void onCommand(String command) {
        if (command == null) return;
        String normalized = command.trim().toUpperCase(Locale.ROOT);
        if ("ATZ".equals(normalized) || "ATI".equals(normalized)) {
            verificationPending = true;
            identity = null;
        }
    }

    synchronized Result onResponse(String response) {
        if (!identificationAllowed) return Result.REJECTED;
        if (!verificationPending) return identity == null ? Result.REJECTED : Result.PASS_THROUGH;
        String line = response == null ? "" : response.trim();
        if (">".equals(line)) {
            verificationPending = false;
            return Result.REJECTED;
        }
        boolean complete = line.endsWith(">");
        if (complete) line = line.substring(0, line.length() - 1).trim();
        String upper = line.toUpperCase(Locale.ROOT);
        if (ELM.matcher(line).matches() || STN.matcher(line).matches()) {
            identity = line;
            verificationPending = false;
            return Result.VERIFIED;
        }
        // Adapter echo/OK can precede the model string. Keep waiting for the response to ATZ/ATI.
        if ("ATZ".equals(upper) || "ATI".equals(upper) || "OK".equals(upper) || line.isEmpty()) {
            return Result.WAIT;
        }
        if (complete || line.contains(">") || "?".equals(upper) || "ERROR".equals(upper)
                || upper.startsWith("NODATA") || upper.startsWith("UNABLE")) {
            verificationPending = false;
            return Result.REJECTED;
        }
        return Result.WAIT;
    }

    synchronized void resetForBluetoothTarget(String name, String address) {
        identificationAllowed = BluetoothProtocolPolicy.mayIdentify(name, address);
        reset();
    }

    synchronized void reset() { verificationPending = true; identity = null; }

    synchronized boolean allowsCommand(String command) {
        if (!identificationAllowed || command == null) return false;
        String value = command.trim().toUpperCase(Locale.ROOT);
        if (value.contains("\r") || value.contains("\n")) return false;
        value = value.replace(" ", "").replace("\t", "");
        if ("ATZ".equals(value) || "ATI".equals(value)) {
            onCommand(value);
            return true;
        }
        if (identity == null) return false;
        if (value.matches("AT(?:WS|PC|D|LP|DP|MA|E[01]|L[01]|S[01]|H[01]|SP[0-9A-C]|SPA[0-9A-C]|AT[012]|ST[0-9A-F]{2}|SH[0-9A-F]{3,8}|CRA(?:[0-9A-F]{3,8})?)")) return true;
        if (!value.matches("[0-9A-F]{2,}")) return false;
        return BluetoothAdapterPolicy.isSafeRequest(value);
    }

    synchronized String identity() { return identity; }
    synchronized boolean isPending() { return verificationPending; }
}
