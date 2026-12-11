package huffman.trace;

import huffman.core.FrequencyTable;
import huffman.core.HuffmanTree;
import huffman.ds.MinPriorityQueue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Huffman coding, step by step. Builds exactly the same tree as {@link HuffmanTree}. */
public final class HuffmanTracer extends Tracer {

    private static final AlgorithmInfo INFO = new AlgorithmInfo(
        "Huffman coding",
        "Gives <b>short codes to frequent symbols</b> and long codes to rare ones. The codes come from a binary "
            + "tree built greedily: always join the two least frequent nodes.",
        new String[] {
            "Count how often each symbol appears (frequency table).",
            "Put one leaf per symbol into a min-heap (priority queue).",
            "Take out the two smallest, join them under a new parent (their sum), put the parent back.",
            "Repeat until one node is left: the root of the tree.",
            "Walk the tree: left = 0, right = 1. The path to a leaf is its code.",
            "Replace every symbol by its code."
        },
        new String[][] {
            {"Count symbols", "O(n log k)"},
            {"Build the heap", "O(k log k)"},
            {"Build the tree (k − 1 merges)", "O(k log k)"},
            {"Assign codes (visit every node)", "O(k)"},
            {"Encode the text", "O(n)"},
            {"Total", "O(n log k)"}
        },
        "O(n log n)",
        "O(k) for the tree and the code table (k = different symbols)",
        new String[] {
            "<b>TreeMap</b>: frequency table and code table, kept in order",
            "<b>MinPriorityQueue</b> (our binary min-heap): gives the two smallest nodes in O(log k)",
            "<b>Binary tree</b> of nodes: the Huffman tree itself"
        },
        new String[] {
            "// Step 1: count every symbol",
            "Map<Integer, Integer> freq = new TreeMap<>();",
            "for (int c : text)",
            "    freq.merge(c, 1, Integer::sum);       // O(log k)",
            "",
            "// Step 2: one leaf per symbol in a min-heap",
            "MinPriorityQueue<Node> heap = new MinPriorityQueue<>();",
            "for (var e : freq.entrySet())",
            "    heap.add(new Node(e.getKey(), e.getValue()));",
            "",
            "// Step 3: join the two smallest until one is left",
            "while (heap.size() > 1) {",
            "    Node left  = heap.poll();             // O(log k)",
            "    Node right = heap.poll();             // O(log k)",
            "    heap.add(new Node(left, right));      // freq = sum",
            "}",
            "Node root = heap.poll();",
            "",
            "// Step 4: left = 0, right = 1",
            "void assignCodes(Node node, String code) {",
            "    if (node.isLeaf()) {",
            "        codes.put(node.symbol, code);",
            "        return;",
            "    }",
            "    assignCodes(node.left,  code + \"0\");",
            "    assignCodes(node.right, code + \"1\");",
            "}",
            "",
            "// Step 5: replace every symbol by its code",
            "for (int c : text)",
            "    out.append(codes.get(c));             // O(1)",
        });

    /** A tree node. Ties are broken by creation order, like the real HuffmanNode. */
    private static final class Node implements Comparable<Node> {
        final int symbol;
        final int freq;
        final int id;
        final Node left;
        final Node right;
        final String contents;

        Node(int symbol, int freq, int id) {
            this.symbol = symbol;
            this.freq = freq;
            this.id = id;
            this.left = null;
            this.right = null;
            this.contents = label(symbol);
        }

        Node(Node left, Node right, int id) {
            this.symbol = -1;
            this.freq = left.freq + right.freq;
            this.id = id;
            this.left = left;
            this.right = right;
            String c = left.contents + right.contents;
            this.contents = c.length() > 5 ? c.substring(0, 4) + "…" : c;
        }

        boolean isLeaf() {
            return left == null;
        }

        String name() {
            return isLeaf() ? "'" + contents + "'" : "{" + contents + "}";
        }

        @Override
        public int compareTo(Node o) {
            int c = Integer.compare(freq, o.freq);
            return c != 0 ? c : Integer.compare(id, o.id);
        }
    }

    private final TreeMap<Integer, Integer> freq = new TreeMap<>();
    private final TreeMap<Integer, String> codes = new TreeMap<>();
    private MinPriorityQueue<Node> heap;
    private Integer hiFreq;
    private Integer hiCode;
    private Node hiNode;
    private boolean hiTop;

    @Override
    public AlgorithmInfo info() {
        return INFO;
    }

    @Override
    protected List<TraceStep.Panel> panels() {
        List<TraceStep.Panel> panels = new ArrayList<>();
        List<TraceStep.Cell> f = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : freq.entrySet()) {
            f.add(new TraceStep.Cell(label(e.getKey()), "× " + e.getValue(), e.getKey().equals(hiFreq)));
        }
        panels.add(new TraceStep.Panel("Frequency table (TreeMap)", TraceStep.Kind.MAP, f));
        if (heap != null) {
            List<TraceStep.Cell> h = new ArrayList<>();
            List<Node> array = heap.toList();
            for (int i = 0; i < array.size(); i++) {
                Node n = array.get(i);
                h.add(new TraceStep.Cell(n.isLeaf() ? n.contents : "{" + n.contents + "}", String.valueOf(n.freq),
                        n == hiNode || (hiTop && i == 0)));
            }
            panels.add(new TraceStep.Panel("Min-heap (our MinPriorityQueue, drawn as a tree)", TraceStep.Kind.HEAP, h));
        }
        if (!codes.isEmpty()) {
            List<TraceStep.Cell> c = new ArrayList<>();
            for (Map.Entry<Integer, String> e : codes.entrySet()) {
                c.add(new TraceStep.Cell(label(e.getKey()), e.getValue(), e.getKey().equals(hiCode)));
            }
            panels.add(new TraceStep.Panel("Code table (TreeMap)", TraceStep.Kind.MAP, c));
        }
        return panels;
    }

    private void clearHighlights() {
        hiFreq = null;
        hiCode = null;
        hiNode = null;
        hiTop = false;
    }

    @Override
    protected void run(int[] text) {
        freq.clear();
        codes.clear();
        heap = null;
        clearHighlights();
        int n = text.length;
        snap("Start", "We start with an <b>empty frequency table</b>. It will count how many times each symbol "
                + "appears.", "O(1)", 1);
        if (n == 0) {
            snap("Nothing to do", "The text is empty, so there is nothing to compress.", "O(1)");
            return;
        }

        // Step 1: count.
        for (int i = 0; i < n; i++) {
            inputFrom = i;
            inputTo = i + 1;
            inputDone = i;
            int c = text[i];
            freq.merge(c, 1, Integer::sum);
            hiFreq = c;
            vars.put("c", "'" + label(c) + "'");
            vars.put("freq.size()", String.valueOf(freq.size()));
            snap("Count '" + label(c) + "'", "Read symbol " + (i + 1) + " of " + n + ": <b>'" + esc(label(c))
                    + "'</b>. Its count goes up to <b>" + freq.get(c) + "</b>.", "O(log k)", 2, 3);
        }
        inputFrom = inputTo = -1;
        inputDone = n;
        clearHighlights();
        vars.remove("c");

        // Step 2: leaves into the heap.
        heap = new MinPriorityQueue<>();
        int id = 0;
        snap("Create the min-heap", "Every symbol becomes a <b>leaf</b>. The leaves go into a <b>min-heap</b>: "
                + "a binary tree where every parent is smaller than its children, so the smallest is always on top.",
                "O(1)", 6);
        for (Map.Entry<Integer, Integer> e : freq.entrySet()) {
            Node leaf = new Node(e.getKey(), e.getValue(), id++);
            heap.add(leaf);
            hiNode = leaf;
            vars.put("heap.size()", String.valueOf(heap.size()));
            snap("Add leaf '" + label(e.getKey()) + "'", "Add leaf <b>" + esc(leaf.name()) + "</b> (" + leaf.freq
                    + "). It goes to the end of the array, then <b>moves up</b> while it is smaller than its parent.",
                    "O(log k)", 7, 8);
        }
        clearHighlights();

        // Step 3: merges.
        if (heap.size() == 1) {
            snap("Only one symbol", "There is a single different symbol, so the tree is just one leaf. "
                    + "We will give it the code <b>0</b>.", "O(1)", 11);
        }
        while (heap.size() > 1) {
            hiTop = true;
            snap("Take the smallest", "The smallest node is always at the <b>top</b> of the heap (index 0): <b>"
                    + esc(heap.peek().name()) + "</b> (" + heap.peek().freq + ").", "O(1)", 11);
            hiTop = false;
            Node left = heap.poll();
            vars.put("left", left.name() + " " + left.freq);
            vars.put("heap.size()", String.valueOf(heap.size()));
            hiTop = true;
            snap("left = poll()", "Remove it: the last element moves to the top and <b>sinks down</b> until the heap "
                    + "is valid again. Now the next smallest is on top: <b>" + esc(heap.peek().name()) + "</b>.",
                    "O(log k)", 12);
            hiTop = false;
            Node right = heap.poll();
            vars.put("right", right.name() + " " + right.freq);
            vars.put("heap.size()", String.valueOf(heap.size()));
            snap("right = poll()", "Remove the second smallest: <b>" + esc(right.name()) + "</b> (" + right.freq
                    + ").", "O(log k)", 13);
            Node parent = new Node(left, right, id++);
            heap.add(parent);
            hiNode = parent;
            vars.put("parent", parent.name() + " " + parent.freq);
            vars.put("heap.size()", String.valueOf(heap.size()));
            snap("Join them", "New parent: <b>" + left.freq + " + " + right.freq + " = " + parent.freq
                    + "</b>. The smaller one is the left child (0), the other the right child (1). "
                    + "The parent goes back into the heap.", "O(log k)", 14);
            clearHighlights();
            vars.remove("left");
            vars.remove("right");
            vars.remove("parent");
        }
        Node root = heap.poll();
        hiNode = null;
        vars.put("root", root.name() + " " + root.freq);
        vars.put("heap.size()", "0");
        snap("The root", "One node is left: the <b>root</b> of the Huffman tree. Its frequency " + root.freq
                + " is the length of the whole text.", "O(log k)", 16);

        // Step 4: codes.
        vars.remove("heap.size()");
        assign(root, "", true);
        clearHighlights();
        vars.remove("code");
        vars.remove("node");

        // Step 5: encode.
        long bits = 0;
        for (int i = 0; i < n; i++) {
            inputFrom = i;
            inputTo = i + 1;
            inputDone = i;
            String code = codes.get(text[i]);
            bits += code.length();
            hiCode = text[i];
            output.add(code + "\n" + label(text[i]));
            vars.put("c", "'" + label(text[i]) + "'");
            vars.put("bits so far", String.valueOf(bits));
            snap("Encode '" + label(text[i]) + "'", "Look up <b>'" + esc(label(text[i])) + "'</b> in the code table "
                    + "and write <b>" + code + "</b> (" + code.length() + " bit" + (code.length() == 1 ? "" : "s")
                    + " instead of 8).", "O(1)", 29, 30);
        }
        inputFrom = inputTo = -1;
        inputDone = n;
        clearHighlights();
        vars.remove("c");
        long original = 0;
        for (int s : text) {
            original += huffman.core.Symbols.originalBitLength(s, false);
        }
        snap("Done ✓", "The text needs <b>" + bits + " bits</b> instead of " + original + " (" +
                String.format(java.util.Locale.US, "%.1f", 100.0 * (original - bits) / original) + "% smaller).", "", 29);
    }

    private void assign(Node node, String code, boolean isRoot) {
        vars.put("node", node.name());
        vars.put("code", q(code));
        if (node.isLeaf()) {
            String c = isRoot ? "0" : code;
            codes.put(node.symbol, c);
            hiCode = node.symbol;
            snap("Code for '" + node.contents + "'", "Reached the leaf <b>" + esc(node.name()) + "</b>. The path from the root "
                    + "spells its code: <b>" + c + "</b>." + (isRoot ? " (A one-leaf tree has no path, so we use 0.)" : "")
                    + " Frequent symbols are near the root, so their codes are short.", "O(1)", 20, 21);
            return;
        }
        if (isRoot) {
            snap("Walk the tree", "Start at the root with an empty code. Going <b>left adds 0</b>, going "
                    + "<b>right adds 1</b> (recursion, like a pre-order traversal).", "O(1)", 19);
        }
        assign(node.left, code + "0", false);
        assign(node.right, code + "1", false);
    }

    @Override
    public long encodedBits(int[] symbols) {
        FrequencyTable t = new FrequencyTable(huffman.core.SymbolKind.TEXT);
        for (int s : symbols) {
            t.add(s);
        }
        return new HuffmanTree(t).encodedBits();
    }

    /** The codes found by the last trace (for tests). */
    public Map<Integer, String> lastCodes() {
        return new TreeMap<>(codes);
    }
}
