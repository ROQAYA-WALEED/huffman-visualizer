package huffman.trace;

import huffman.core.LzwCompression;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** LZW, step by step. */
public final class LzwTracer extends Tracer {

    private static final AlgorithmInfo INFO = new AlgorithmInfo(
        "LZW (Lempel–Ziv–Welch)",
        "A <b>dictionary</b> method (used in GIF images). It starts knowing single symbols and <b>learns "
            + "longer pieces</b> while it reads. A repeated piece is then written as one code.",
        new String[] {
            "Put every single symbol in the dictionary with codes 0, 1, 2, …",
            "Keep w = the longest piece read so far that is in the dictionary.",
            "Read the next symbol c. If w + c is in the dictionary, w grows.",
            "If not: output the code of w, learn w + c as a new word, and start again with w = c.",
            "At the end, output the code of w.",
            "The decoder rebuilds the same dictionary itself, so it is never stored."
        },
        new String[][] {
            {"Look up w + c in the hash map", "O(1) average"},
            {"Add a new word", "O(1) average"},
            {"Whole text", "O(n) on average"},
            {"Decode (list lookup by code)", "O(n)"}
        },
        "O(n)",
        "O(d): the dictionary (d = number of words learned)",
        new String[] {
            "<b>HashMap&lt;String, Integer&gt;</b>: the dictionary, word → code, lookups in O(1) on average",
            "<b>ArrayList</b>: the output codes (and, when decoding, code → word by index)"
        },
        new String[] {
            "Map<String, Integer> dict = new HashMap<>();",
            "for (int c : alphabet)",
            "    dict.put(\"\" + c, dict.size());     // codes 0, 1, 2, …",
            "String w = \"\";",
            "for (int c : text) {",
            "    String wc = w + c;",
            "    if (dict.containsKey(wc)) {         // O(1) average",
            "        w = wc;                         // keep growing",
            "    } else {",
            "        out.add(dict.get(w));           // write w's code",
            "        dict.put(wc, dict.size());      // learn a new word",
            "        w = \"\" + c;",
            "    }",
            "}",
            "if (!w.isEmpty()) out.add(dict.get(w));",
        });

    private final LinkedHashMap<String, Integer> dict = new LinkedHashMap<>();   // keeps insertion order for drawing
    private String hiWord;

    @Override
    public AlgorithmInfo info() {
        return INFO;
    }

    private static String show(String word) {
        StringBuilder sb = new StringBuilder();
        word.codePoints().forEach(cp -> sb.append(label(cp)));
        return sb.toString();
    }

    @Override
    protected List<TraceStep.Panel> panels() {
        List<TraceStep.Cell> cells = new ArrayList<>();
        for (Map.Entry<String, Integer> e : dict.entrySet()) {
            cells.add(new TraceStep.Cell(show(e.getKey()), "→ " + e.getValue(), e.getKey().equals(hiWord)));
        }
        return List.of(new TraceStep.Panel("Dictionary (HashMap: word → code)", TraceStep.Kind.MAP, cells));
    }

    @Override
    protected void run(int[] text) {
        dict.clear();
        hiWord = null;
        int n = text.length;
        snap("Start", "An empty <b>hash map</b> will be the dictionary: it maps a word to its code.", "O(1)", 0);
        for (int s : LzwCompression.alphabetOf(text)) {
            String w = LzwCompression.word(s);
            dict.put(w, dict.size());
            hiWord = w;
            snap("Add '" + label(s) + "'", "Every single symbol of the text starts in the dictionary. <b>'" + esc(label(s))
                    + "'</b> gets code <b>" + dict.get(w) + "</b>.", "O(1)", 1, 2);
        }
        hiWord = null;
        String w = "";
        int wStart = 0;
        vars.put("w", q(""));
        snap("Empty w", "<b>w</b> is the piece we are reading. It starts empty.", "O(1)", 3);
        for (int i = 0; i < n; i++) {
            int c = text[i];
            String wc = w + LzwCompression.word(c);
            inputFrom = wStart;
            inputTo = i + 1;
            inputDone = wStart;
            vars.put("c", "'" + label(c) + "'");
            vars.put("wc", q(show(wc)));
            hiWord = null;
            snap("Read '" + label(c) + "'", "Read <b>'" + esc(label(c)) + "'</b>. Is <b>\"" + esc(show(wc))
                    + "\"</b> already in the dictionary? Ask the hash map.", "O(1) avg", 4, 5, 6);
            if (dict.containsKey(wc)) {
                w = wc;
                hiWord = wc;
                vars.put("w", q(show(w)));
                snap("Found it", "Yes, <b>\"" + esc(show(wc)) + "\"</b> has code " + dict.get(wc)
                        + ". Keep it and try to make it longer: <b>w = \"" + esc(show(w)) + "\"</b>.", "O(1)", 7);
            } else {
                int code = dict.get(w);
                output.add(code + "\n" + show(w));
                hiWord = w;
                inputTo = i;
                snap("Output " + code, "No. So <b>\"" + esc(show(w)) + "\"</b> is the longest known piece: write its code <b>"
                        + code + "</b>.", "O(1) avg", 9);
                dict.put(wc, dict.size());
                hiWord = wc;
                vars.put("dict.size()", String.valueOf(dict.size()));
                snap("Learn \"" + show(wc) + "\"", "Learn the new word <b>\"" + esc(show(wc)) + "\" → " + dict.get(wc)
                        + "</b>. Next time this piece appears, it costs only one code.", "O(1) avg", 10);
                w = LzwCompression.word(c);
                wStart = i;
                inputFrom = i;
                inputTo = i + 1;
                inputDone = i;
                hiWord = w;
                vars.put("w", q(show(w)));
                snap("Restart with '" + label(c) + "'", "Start a new piece with the symbol we just read: <b>w = \""
                        + esc(show(w)) + "\"</b>.", "O(1)", 11);
            }
        }
        vars.remove("c");
        vars.remove("wc");
        if (!w.isEmpty()) {
            int code = dict.get(w);
            output.add(code + "\n" + show(w));
            hiWord = w;
            inputFrom = wStart;
            inputTo = n;
            snap("Last piece", "The text ended. Write the code of the last piece <b>\"" + esc(show(w)) + "\" → " + code
                    + "</b>.", "O(1)", 14);
        }
        inputFrom = inputTo = -1;
        inputDone = n;
        hiWord = null;
        LzwCompression.Result r = LzwCompression.encode(text);
        long original = 0;
        for (int s : text) {
            original += huffman.core.Symbols.originalBitLength(s, false);
        }
        snap("Done ✓", n == 0 ? "The text is empty." : "<b>" + r.codes().size() + " codes</b> for " + n + " symbols. With "
                + r.dictionarySize() + " words, each code needs " + r.bitsPerCode() + " bits: <b>" + r.encodedBits()
                + " bits</b> instead of " + original + ". The longer and more repetitive the text, the better LZW gets.",
                "", 14);
    }

    @Override
    public long encodedBits(int[] symbols) {
        return LzwCompression.encode(symbols).encodedBits();
    }
}
