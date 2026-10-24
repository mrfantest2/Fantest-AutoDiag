package com.fr3ts0n.ecu.gui.androbd;

import org.junit.Test;
import static org.junit.Assert.*;

public class ScannerLaunchTest {
    @Test public void acceptsOnlyReadOnlyWorkspaceRoutes() {
        assertEquals(ScannerLaunch.SCAN, ScannerLaunch.requestedPage("SCAN"));
        assertEquals(ScannerLaunch.LIVE, ScannerLaunch.requestedPage("LIVE"));
        assertEquals(ScannerLaunch.FAULT_CODES, ScannerLaunch.requestedPage("FAULT_CODES"));
        assertEquals(ScannerLaunch.REPORTS, ScannerLaunch.requestedPage("REPORTS"));
    }
    @Test public void scanShortcutsRequireARealAdapterFlow() {
        assertTrue(ScannerLaunch.requiresAdapter(ScannerLaunch.SCAN));
        assertTrue(ScannerLaunch.requiresAdapter(ScannerLaunch.LIVE));
        assertTrue(ScannerLaunch.requiresAdapter(ScannerLaunch.FAULT_CODES));
        assertFalse(ScannerLaunch.requiresAdapter(ScannerLaunch.REPORTS));
        assertFalse(ScannerLaunch.requiresAdapter(null));
    }
    @Test public void rejectsUnknownAndWriteRoutes() {
        for (String page : new String[]{null, "CLEAR_CODES", "WRITE", "DEMO", "scan", ""}) {
            assertNull(ScannerLaunch.requestedPage(page));
        }
    }
}
