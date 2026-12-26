package com.captaincody.easyenergyexpanded.crystal;

import java.util.Locale;

/** Writes amounts of energy the way people say them. */
public final class Fe {
    private static final String[] UNITS = {"", "K", "M", "B", "T", "Q"};

    /** Like "4 M FE" or "64.1 B FE". Rounded down, so it never shows more than there is. */
    public static String amount(long fe) {
        return number(fe) + " FE";
    }

    public static String number(long fe) {
        if (fe < 10_000) {
            return String.format(Locale.ROOT, "%,d", fe);
        }
        double value = fe;
        int unit = 0;
        while (value >= 1000 && unit < UNITS.length - 1) {
            value /= 1000;
            unit++;
        }
        value = Math.floor(value * 10 + 1e-9) / 10;
        return (value == Math.floor(value) || value >= 100 ? String.format(Locale.ROOT, "%d", (long) value)
                : String.format(Locale.ROOT, "%.1f", value)) + " " + UNITS[unit];
    }

    private Fe() {}
}
