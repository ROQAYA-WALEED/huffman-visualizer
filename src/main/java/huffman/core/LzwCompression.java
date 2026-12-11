package huffman.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * LZW (Lempel–Ziv–Welch): a dictionary-based compression, used in GIF images and the Unix "compress" tool.
 *
 * <p>Idea: start with a dictionary of all single symbols. Read the text and keep the longest piece "w"
 * that is already in the dictionary. When "w + next symbol" is new, output the code of "w" and
 * <b>learn</b> "w + next symbol" as a new dictionary word. Repeated pieces get longer and longer codes
 * for the same price, so repetitive text shrinks.
 *
 * <p>Data structures: the encoder uses a {@link HashMap} (word → code, lookup O(1) on average);
 * the decoder uses an {@link ArrayList} (code → word, lookup by index O(1)).
 * The decoder rebuilds the very same dictionary while reading, so the dictionary is never stored.
 */
public final class LzwCompression {

    /**
     * The output of LZW.
     *
     * @param alphabet       the starting single symbols, sorted (code i = alphabet.get(i))
     * @param codes          the output codes
     * @param dictionarySize the size of the dictionary at the end
     */
    public record Result(List<Integer> alphabet, List<Integer> codes, int dictionarySize) {

        /** Bits per code: enough for the biggest code. */
        public int bitsPerCode() {
            int bits = 1;
            while ((1L << bits) < dictionarySize) {
                bits++;
            }
            return bits;
        }

        public long encodedBits() {
            return (long) codes.size() * bitsPerCode();
        }
    }

    private LzwCompression() {
    }

    /** The starting alphabet: the different symbols of the input, in order. */
    public static List<Integer> alphabetOf(int[] symbols) {
        TreeSet<Integer> set = new TreeSet<>();
        for (int s : symbols) {
            set.add(s);
        }
        return new ArrayList<>(set);
    }

    /** A dictionary word as a String key (a symbol is one code point). */
    public static String word(int... symbols) {
        StringBuilder sb = new StringBuilder();
        for (int s : symbols) {
            sb.appendCodePoint(s);
        }
        return sb.toString();
    }

    /** O(n) on average: one hash lookup per symbol. */
    public static Result encode(int[] symbols) {
        List<Integer> alphabet = alphabetOf(symbols);
        Map<String, Integer> dictionary = new HashMap<>();
        for (int s : alphabet) {
            dictionary.put(word(s), dictionary.size());
        }
        List<Integer> codes = new ArrayList<>();
        String w = "";
        for (int s : symbols) {
            String wc = w + word(s);
            if (dictionary.containsKey(wc)) {
                w = wc;
            } else {
                codes.add(dictionary.get(w));
                dictionary.put(wc, dictionary.size());
                w = word(s);
            }
        }
        if (!w.isEmpty()) {
            codes.add(dictionary.get(w));
        }
        return new Result(alphabet, codes, dictionary.size());
    }

    /** O(n): one list lookup per code. */
    public static int[] decode(Result result) {
        List<String> dictionary = new ArrayList<>();
        for (int s : result.alphabet()) {
            dictionary.add(word(s));
        }
        StringBuilder out = new StringBuilder();
        String previous = null;
        for (int code : result.codes()) {
            String entry;
            if (code < dictionary.size()) {
                entry = dictionary.get(code);
            } else if (code == dictionary.size() && previous != null) {
                // The tricky case: the code was created in the very last step ("cScSc" pattern).
                entry = previous + previous.substring(0, previous.offsetByCodePoints(0, 1));
            } else {
                throw new IllegalArgumentException("Bad LZW code: " + code);
            }
            out.append(entry);
            if (previous != null) {
                dictionary.add(previous + entry.substring(0, entry.offsetByCodePoints(0, 1)));
            }
            previous = entry;
        }
        return out.toString().codePoints().toArray();
    }
}
