package huffman.trace;

/**
 * The fixed facts about an algorithm, shown under the visualization.
 *
 * @param name          e.g. "Huffman coding"
 * @param summary       one or two sentences
 * @param howItWorks    numbered steps
 * @param complexity    rows of {operation, cost}
 * @param bigO          the overall class, one of O(1), O(log n), O(n), O(n log n), O(n²)
 * @param space         space complexity
 * @param structures    the data structures used, one line each
 * @param code          the code shown on the right
 */
public record AlgorithmInfo(String name, String summary, String[] howItWorks, String[][] complexity,
                            String bigO, String space, String[] structures, String[] code) {
}
