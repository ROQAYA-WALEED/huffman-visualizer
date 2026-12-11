package huffman.core;

/**
 * Encodes text into a string of '0' and '1' characters and decodes it back.
 * Meant for the learning views, where we want to see every bit.
 * (Files use {@link HuffmanFileCompressor}, which writes real bits.)
 */
public final class TextCodec {

    private TextCodec() {
    }

    /** Replaces every character with its Huffman code. */
    public static String encode(String text, HuffmanTree tree) {
        StringBuilder bits = new StringBuilder();
        text.codePoints().forEach(cp -> bits.append(tree.getCode(cp)));
        return bits.toString();
    }

    /**
     * Decodes bits by walking the tree: start at the root, go left on 0 and right on 1,
     * and when we reach a leaf, output its symbol and jump back to the root.
     */
    public static String decode(String bits, HuffmanTree tree) {
        HuffmanNode root = tree.getRoot();
        StringBuilder text = new StringBuilder();
        if (root == null) {
            return "";
        }
        if (root.isLeaf()) {                       // single-symbol tree: every bit is one symbol
            for (int i = 0; i < bits.length(); i++) {
                text.appendCodePoint(root.getSymbol());
            }
            return text.toString();
        }
        HuffmanNode node = root;
        for (int i = 0; i < bits.length(); i++) {
            char bit = bits.charAt(i);
            if (bit == '0') {
                node = node.getLeft();
            } else if (bit == '1') {
                node = node.getRight();
            } else {
                throw new IllegalArgumentException("Not a bit at position " + i + ": " + bit);
            }
            if (node.isLeaf()) {
                text.appendCodePoint(node.getSymbol());
                node = root;
            }
        }
        if (node != root) {
            throw new IllegalArgumentException("The bits end in the middle of a code");
        }
        return text.toString();
    }
}
