package com.meetech.hrms.common.util;

/**
 * How sensitive values look on screen and in APIs (Coding Standards §11.3). Full values are shown
 * only through the permission-checked, logged "reveal" endpoints.
 */
public final class Masking {

    private static final char MASK = 'X';

    private Masking() {
    }

    /** ABCDE1234F → XXXXX1234F (last 5 visible, as in the design system). */
    public static String pan(String pan) {
        return keepLast(pan, 5);
    }

    /** 123412341234 → XXXX-XXXX-1234. */
    public static String aadhaar(String aadhaar) {
        if (aadhaar == null || aadhaar.length() < 4) {
            return aadhaar == null ? null : "XXXX-XXXX-XXXX";
        }
        return "XXXX-XXXX-" + aadhaar.substring(aadhaar.length() - 4);
    }

    /** 000123454321 → XXXXXXXX4321 (fixed 8 X, so the length is not revealed). */
    public static String bankAccount(String account) {
        if (account == null) {
            return null;
        }
        return "XXXXXXXX" + (account.length() > 4 ? account.substring(account.length() - 4) : "");
    }

    /** Generic: everything but the last {@code visible} characters becomes X. */
    public static String keepLast(String value, int visible) {
        if (value == null) {
            return null;
        }
        int hidden = Math.max(0, value.length() - visible);
        return String.valueOf(MASK).repeat(hidden) + value.substring(hidden);
    }
}
