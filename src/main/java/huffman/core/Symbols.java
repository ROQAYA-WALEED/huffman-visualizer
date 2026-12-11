package huffman.core;

import java.nio.charset.StandardCharsets;

/** Helpers that turn symbols into readable labels and binary strings for the GUI. */
public final class Symbols {

    private Symbols() {
    }

    /** A short label for a symbol: spaces and control characters get visible names. */
    public static String label(int symbol, boolean isByte) {
        switch (symbol) {
            case ' ': return "␣";
            case '\n': return "\\n";
            case '\r': return "\\r";
            case '\t': return "\\t";
            default: break;
        }
        if (isByte) {
            return (symbol >= 33 && symbol <= 126) ? String.valueOf((char) symbol) : String.format("0x%02X", symbol);
        }
        if (Character.isISOControl(symbol) || !Character.isDefined(symbol)) {
            return String.format("U+%04X", symbol);
        }
        return new String(Character.toChars(symbol));
    }

    /** A longer description, e.g. "space", "newline", "U+0645". */
    public static String describe(int symbol, boolean isByte) {
        switch (symbol) {
            case ' ': return "space";
            case '\n': return "newline";
            case '\r': return "carriage return";
            case '\t': return "tab";
            default: break;
        }
        if (isByte) {
            return String.format("byte %d (0x%02X)", symbol, symbol);
        }
        String kind = Character.isLetter(symbol) ? "letter"
                : Character.isDigit(symbol) ? "digit"
                : Character.isWhitespace(symbol) ? "space"
                : Character.getType(symbol) == Character.OTHER_SYMBOL ? "symbol"
                : Character.isISOControl(symbol) ? "control"
                : "punctuation";
        return String.format("%s (U+%04X)", kind, symbol);
    }

    /**
     * How the symbol is stored without compression: 8 bits for a byte, or the
     * UTF-8 bytes of a character (1 to 4 bytes), written in binary.
     */
    public static String originalBinary(int symbol, boolean isByte) {
        byte[] bytes = isByte
                ? new byte[] {(byte) symbol}
                : new String(Character.toChars(symbol)).getBytes(StandardCharsets.UTF_8);
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(toBinary8(b & 0xFF));
        }
        return sb.toString();
    }

    /** Number of bits the symbol takes without compression. */
    public static int originalBitLength(int symbol, boolean isByte) {
        if (isByte) {
            return 8;
        }
        return 8 * new String(Character.toChars(symbol)).getBytes(StandardCharsets.UTF_8).length;
    }

    /** An 8-digit binary string, e.g. 65 -> "01000001". */
    public static String toBinary8(int value) {
        if (value < 0 || value > 255) {
            throw new IllegalArgumentException("Value must be 0..255: " + value);
        }
        StringBuilder sb = new StringBuilder(8);
        for (int bit = 7; bit >= 0; bit--) {
            sb.append((value >> bit) & 1);
        }
        return sb.toString();
    }
}
