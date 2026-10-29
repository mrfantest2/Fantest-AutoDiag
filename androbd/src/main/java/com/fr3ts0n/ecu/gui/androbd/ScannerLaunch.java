package com.fr3ts0n.ecu.gui.androbd;

/** Validated workspace destinations for the existing scanner engine. */
public final class ScannerLaunch {
    public static final String EXTRA_PAGE = "win.fantest.autodiag.SCANNER_PAGE";
    public static final String SCAN = "SCAN";
    public static final String LIVE = "LIVE";
    public static final String FAULT_CODES = "FAULT_CODES";
    public static final String REPORTS = "REPORTS";

    private ScannerLaunch() {}

    public static String requestedPage(String page) {
        if (SCAN.equals(page) || LIVE.equals(page) || FAULT_CODES.equals(page) || REPORTS.equals(page)) {
            return page;
        }
        return null;
    }

    public static boolean requiresAdapter(String page) {
        return SCAN.equals(page) || LIVE.equals(page) || FAULT_CODES.equals(page);
    }
}
