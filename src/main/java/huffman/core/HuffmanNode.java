package huffman.core;

/**
 * A node of the Huffman tree.
 *
 * <ul>
 *   <li>A <b>leaf</b> holds one symbol (a character or a byte) and how many times it appears.</li>
 *   <li>An <b>internal node</b> has no symbol; its frequency is the sum of its two children.</li>
 * </ul>
 *
 * <p>Nodes are compared by frequency. When two frequencies are equal we compare the
 * creation order ({@code id}), so the tree is always built the same way. This matters:
 * the decompressor rebuilds the tree from the saved frequencies and must get the exact same tree.
 */
public final class HuffmanNode implements Comparable<HuffmanNode> {

    /** Value of {@link #symbol} for internal nodes. */
    public static final int NO_SYMBOL = -1;

    private final int symbol;
    private final long frequency;
    private final HuffmanNode left;
    private final HuffmanNode right;
    private final int id;

    /** Creates a leaf. */
    HuffmanNode(int symbol, long frequency, int id) {
        this(symbol, frequency, null, null, id);
    }

    /** Creates an internal node that joins two subtrees. */
    HuffmanNode(HuffmanNode left, HuffmanNode right, int id) {
        this(NO_SYMBOL, left.frequency + right.frequency, left, right, id);
    }

    private HuffmanNode(int symbol, long frequency, HuffmanNode left, HuffmanNode right, int id) {
        if (frequency < 0) {
            throw new IllegalArgumentException("Frequency must be >= 0");
        }
        this.symbol = symbol;
        this.frequency = frequency;
        this.left = left;
        this.right = right;
        this.id = id;
    }

    public boolean isLeaf() {
        return left == null && right == null;
    }

    public int getSymbol() {
        return symbol;
    }

    public long getFrequency() {
        return frequency;
    }

    public HuffmanNode getLeft() {
        return left;
    }

    public HuffmanNode getRight() {
        return right;
    }

    /** Creation order: leaves first (in symbol order), then each new parent. */
    public int getId() {
        return id;
    }

    @Override
    public int compareTo(HuffmanNode other) {
        int byFrequency = Long.compare(frequency, other.frequency);
        return byFrequency != 0 ? byFrequency : Integer.compare(id, other.id);
    }

    @Override
    public String toString() {
        return isLeaf() ? Symbols.label(symbol, false) + ":" + frequency : "(" + frequency + ")";
    }
}
