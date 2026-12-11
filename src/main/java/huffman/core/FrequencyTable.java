package huffman.core;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * Counts how many times each symbol appears. This is step 1 of Huffman coding.
 *
 * <p>The counts are kept in a {@link TreeMap}, so symbols are always listed in order.
 * That keeps the tree building deterministic.
 */
public final class FrequencyTable {

    private final SymbolKind kind;
    private final TreeMap<Integer, Long> counts = new TreeMap<>();
    private long total;

    public FrequencyTable(SymbolKind kind) {
        this.kind = kind;
    }

    /** Counts the characters of a text. Works with any language, e.g. Arabic or emoji. */
    public static FrequencyTable fromText(String text) {
        FrequencyTable table = new FrequencyTable(SymbolKind.TEXT);
        text.codePoints().forEach(table::add);
        return table;
    }

    /** Counts the bytes of an array. */
    public static FrequencyTable fromBytes(byte[] data) {
        FrequencyTable table = new FrequencyTable(SymbolKind.BYTES);
        for (byte b : data) {
            table.add(b & 0xFF);
        }
        return table;
    }

    /** Counts the bytes of a stream. Uses a plain array of 256 counters for speed. */
    public static FrequencyTable fromStream(InputStream in, ProgressListener progress, long expectedLength)
            throws IOException {
        long[] byteCounts = new long[256];
        byte[] buffer = new byte[64 * 1024];
        long done = 0;
        int read;
        while ((read = in.read(buffer)) != -1) {
            for (int i = 0; i < read; i++) {
                byteCounts[buffer[i] & 0xFF]++;
            }
            done += read;
            ProgressListener.report(progress, done, expectedLength);
        }
        FrequencyTable table = new FrequencyTable(SymbolKind.BYTES);
        for (int b = 0; b < 256; b++) {
            table.add(b, byteCounts[b]);
        }
        return table;
    }

    public void add(int symbol) {
        add(symbol, 1);
    }

    public void add(int symbol, long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount must be >= 0");
        }
        if (kind == SymbolKind.BYTES && (symbol < 0 || symbol > 255)) {
            throw new IllegalArgumentException("A byte symbol must be 0..255: " + symbol);
        }
        if (amount == 0) {
            return;
        }
        counts.merge(symbol, amount, Long::sum);
        total += amount;
    }

    public SymbolKind getKind() {
        return kind;
    }

    public boolean isBytes() {
        return kind == SymbolKind.BYTES;
    }

    /** Symbol -> count, sorted by symbol. Read only. */
    public Map<Integer, Long> getCounts() {
        return Collections.unmodifiableMap(counts);
    }

    public long getCount(int symbol) {
        return counts.getOrDefault(symbol, 0L);
    }

    /** Total number of symbols, e.g. the length of the text. */
    public long getTotal() {
        return total;
    }

    /** Number of different symbols. */
    public int getDistinct() {
        return counts.size();
    }

    public boolean isEmpty() {
        return total == 0;
    }

    /**
     * Shannon entropy in bits per symbol: the theoretical minimum average code length.
     * Huffman's average is always between entropy and entropy + 1.
     */
    public double entropy() {
        double h = 0;
        for (long c : counts.values()) {
            double p = (double) c / total;
            h -= p * (Math.log(p) / Math.log(2));
        }
        return h;
    }

    /** Bits needed without compression (8 per byte, or the UTF-8 size of the text). */
    public long originalBits() {
        long bits = 0;
        for (Map.Entry<Integer, Long> e : counts.entrySet()) {
            bits += Symbols.originalBitLength(e.getKey(), isBytes()) * e.getValue();
        }
        return bits;
    }

    /** Bits per symbol for the simplest fixed-length code: ceil(log2(distinct)), at least 1. */
    public int fixedLengthBitsPerSymbol() {
        int bits = 1;
        while ((1L << bits) < counts.size()) {
            bits++;
        }
        return bits;
    }
}
