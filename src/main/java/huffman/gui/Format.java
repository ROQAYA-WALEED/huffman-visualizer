package huffman.gui;

import java.util.Locale;

/** Number formatting helpers. */
public final class Format {

    private Format() {
    }

    public static String bytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        String[] units = {"KB", "MB", "GB", "TB"};
        double value = bytes;
        int unit = -1;
        while (value >= 1024 && unit < units.length - 1) {
            value /= 1024;
            unit++;
        }
        return String.format(Locale.US, "%.1f %s", value, units[unit]);
    }

    public static String bits(long bits) {
        return String.format(Locale.US, "%,d bits", bits);
    }

    public static String number(long n) {
        return String.format(Locale.US, "%,d", n);
    }

    public static String decimal(double d, int places) {
        return String.format(Locale.US, "%." + places + "f", d);
    }

    public static String percent(double p) {
        return String.format(Locale.US, "%.1f%%", p);
    }
}
