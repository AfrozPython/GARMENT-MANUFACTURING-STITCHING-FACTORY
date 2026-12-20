package com.stitchnexus.erp.service;

import java.util.Locale;

public final class NumUtil {
    private NumUtil() {}

    public static double d(String val) {
        if (val == null || val.isBlank()) return 0.0;
        try {
            return Double.parseDouble(val.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    public static int i(String val) {
        return (int) Math.round(d(val));
    }

    public static String fmt1(double v) {
        return String.format(Locale.US, "%.1f", v);
    }

    public static String fmt2(double v) {
        return String.format(Locale.US, "%.2f", v);
    }

    public static String fmt0(double v) {
        return String.format(Locale.US, "%.0f", v);
    }
}
