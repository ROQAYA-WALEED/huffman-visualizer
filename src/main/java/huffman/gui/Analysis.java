package huffman.gui;

import huffman.core.FrequencyTable;
import huffman.core.HuffmanTree;

/**
 * Everything the views need about the current input.
 *
 * @param title what is being analysed, e.g. "Your text" or a file name
 * @param tree  the Huffman tree (it also holds the frequency table)
 * @param text  the typed text, or null when we analyse the bytes of a file
 */
public record Analysis(String title, HuffmanTree tree, String text) {

    public static Analysis ofText(String text) {
        return new Analysis("Your text", new HuffmanTree(FrequencyTable.fromText(text)), text);
    }

    public FrequencyTable table() {
        return tree.getFrequencies();
    }

    public boolean isBytes() {
        return table().isBytes();
    }

    public boolean isEmpty() {
        return tree.isEmpty();
    }

    /** Word for one symbol: "character" or "byte". */
    public String unit() {
        return isBytes() ? "byte" : "character";
    }
}
