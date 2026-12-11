package huffman.core;

import huffman.ds.SinglyLinkedList;

/**
 * Run-Length Encoding (RLE): the simplest compression.
 * A "run" is the same symbol repeated, e.g. "aaaa". We store it once with its count: (a, 4).
 *
 * <p>Data structure: the runs are kept in our own {@link SinglyLinkedList}, because we only ever
 * add at the end (addLast is O(1)) and later read them in order.
 *
 * <p>Works great on data with long repeats (simple images, "aaaaabbbbb"), badly on normal text,
 * where most runs have length 1 and every symbol then needs an extra count byte.
 */
public final class RunLengthEncoding {

    /** Biggest count we store in one run (it fits in one byte). Longer runs are split. */
    public static final int MAX_RUN = 255;

    /** One run: a symbol and how many times it repeats. */
    public record Run(int symbol, int count) {
        @Override
        public String toString() {
            return count + Symbols.label(symbol, false);
        }
    }

    private RunLengthEncoding() {
    }

    /** O(n): every symbol is looked at once. */
    public static SinglyLinkedList<Run> encode(int[] symbols) {
        SinglyLinkedList<Run> runs = new SinglyLinkedList<>();
        int i = 0;
        while (i < symbols.length) {
            int symbol = symbols[i];
            int count = 1;
            while (i + count < symbols.length && symbols[i + count] == symbol && count < MAX_RUN) {
                count++;
            }
            runs.addLast(new Run(symbol, count));
            i += count;
        }
        return runs;
    }

    /** O(n): write every run's symbol "count" times. */
    public static int[] decode(SinglyLinkedList<Run> runs) {
        int total = 0;
        for (Run r : runs) {
            total += r.count();
        }
        int[] out = new int[total];
        int k = 0;
        for (Run r : runs) {
            for (int j = 0; j < r.count(); j++) {
                out[k++] = r.symbol();
            }
        }
        return out;
    }

    /** Size: each run stores the symbol (its normal size) plus one count byte. */
    public static long encodedBits(SinglyLinkedList<Run> runs, boolean bytes) {
        long bits = 0;
        for (Run r : runs) {
            bits += Symbols.originalBitLength(r.symbol(), bytes) + 8;
        }
        return bits;
    }
}
