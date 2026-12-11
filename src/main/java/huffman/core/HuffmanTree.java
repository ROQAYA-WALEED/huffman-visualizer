package huffman.core;

import huffman.ds.LinkedQueue;
import huffman.ds.MinPriorityQueue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Builds a Huffman tree from a {@link FrequencyTable} and gives each symbol its binary code.
 *
 * <h2>The algorithm</h2>
 * <ol>
 *   <li>Make one leaf per symbol and put all leaves in a min-priority queue (smallest frequency first).</li>
 *   <li>While the queue holds more than one node: take out the two smallest, join them under a new
 *       parent whose frequency is their sum, and put the parent back.</li>
 *   <li>The last node left is the root.</li>
 *   <li>Walk from the root to every leaf: going left adds a 0, going right adds a 1.
 *       The path to a leaf is that symbol's code.</li>
 * </ol>
 *
 * <p>Every merge is saved as a {@link BuildStep}, so the GUI can replay the build as an animation.
 */
public final class HuffmanTree {

    /** One merge of the algorithm. */
    public static final class BuildStep {
        private final List<HuffmanNode> queueBefore;
        private final HuffmanNode left;
        private final HuffmanNode right;
        private final HuffmanNode parent;

        BuildStep(List<HuffmanNode> queueBefore, HuffmanNode left, HuffmanNode right, HuffmanNode parent) {
            this.queueBefore = queueBefore;
            this.left = left;
            this.right = right;
            this.parent = parent;
        }

        /** The queue contents before this merge, sorted smallest first. */
        public List<HuffmanNode> getQueueBefore() {
            return queueBefore;
        }

        /** The smallest node, which becomes the left (0) child. */
        public HuffmanNode getLeft() {
            return left;
        }

        /** The second smallest node, which becomes the right (1) child. */
        public HuffmanNode getRight() {
            return right;
        }

        public HuffmanNode getParent() {
            return parent;
        }
    }

    private final FrequencyTable frequencies;
    private final List<HuffmanNode> leaves = new ArrayList<>();
    private final List<BuildStep> steps = new ArrayList<>();
    private final Map<Integer, String> codes = new TreeMap<>();
    private final HuffmanNode root;

    public HuffmanTree(FrequencyTable frequencies) {
        this.frequencies = frequencies;
        this.root = build();
        if (root != null) {
            assignCodes(root, "");
        }
    }

    private HuffmanNode build() {
        // Step 1: one leaf per symbol, in symbol order.
        MinPriorityQueue<HuffmanNode> queue = new MinPriorityQueue<>();
        int nextId = 0;
        for (Map.Entry<Integer, Long> entry : frequencies.getCounts().entrySet()) {
            HuffmanNode leaf = new HuffmanNode(entry.getKey(), entry.getValue(), nextId++);
            leaves.add(leaf);
            queue.add(leaf);
        }
        if (queue.isEmpty()) {
            return null;                       // empty input: no tree
        }

        // Step 2: keep joining the two smallest nodes.
        while (queue.size() > 1) {
            List<HuffmanNode> snapshot = queue.toList();
            Collections.sort(snapshot);
            HuffmanNode left = queue.poll();
            HuffmanNode right = queue.poll();
            HuffmanNode parent = new HuffmanNode(left, right, nextId++);
            queue.add(parent);
            steps.add(new BuildStep(Collections.unmodifiableList(snapshot), left, right, parent));
        }

        // Step 3: the last node is the root.
        return queue.poll();
    }

    /** Step 4: left = 0, right = 1. */
    private void assignCodes(HuffmanNode node, String path) {
        if (node.isLeaf()) {
            // A tree with a single symbol has no edges, so we give it the code "0".
            codes.put(node.getSymbol(), path.isEmpty() ? "0" : path);
            return;
        }
        assignCodes(node.getLeft(), path + "0");
        assignCodes(node.getRight(), path + "1");
    }

    /** The root, or null if the input was empty. */
    public HuffmanNode getRoot() {
        return root;
    }

    public boolean isEmpty() {
        return root == null;
    }

    public FrequencyTable getFrequencies() {
        return frequencies;
    }

    /** The leaves in symbol order (this is also the starting queue of the build). */
    public List<HuffmanNode> getLeaves() {
        return Collections.unmodifiableList(leaves);
    }

    /** Every merge, in order. A tree with n symbols has n - 1 steps. */
    public List<BuildStep> getSteps() {
        return Collections.unmodifiableList(steps);
    }

    /** Symbol -> code, e.g. 'a' -> "10". */
    public Map<Integer, String> getCodes() {
        return Collections.unmodifiableMap(codes);
    }

    public String getCode(int symbol) {
        String code = codes.get(symbol);
        if (code == null) {
            throw new IllegalArgumentException("Symbol not in tree: " + Symbols.describe(symbol, frequencies.isBytes()));
        }
        return code;
    }

    /** Total bits of the compressed data: sum of (frequency x code length). */
    public long encodedBits() {
        long bits = 0;
        for (Map.Entry<Integer, String> e : codes.entrySet()) {
            bits += frequencies.getCount(e.getKey()) * e.getValue().length();
        }
        return bits;
    }

    /** Average bits per symbol after compression. */
    public double averageCodeLength() {
        return frequencies.isEmpty() ? 0 : (double) encodedBits() / frequencies.getTotal();
    }

    /** Height of the tree (a single leaf has height 0). */
    public int height() {
        return height(root);
    }

    private static int height(HuffmanNode node) {
        if (node == null || node.isLeaf()) {
            return 0;
        }
        return 1 + Math.max(height(node.getLeft()), height(node.getRight()));
    }

    /** Breadth-first (level-order) list of nodes, using our own {@link LinkedQueue}. */
    public List<HuffmanNode> levelOrder() {
        List<HuffmanNode> result = new ArrayList<>();
        if (root == null) {
            return result;
        }
        LinkedQueue<HuffmanNode> queue = new LinkedQueue<>();
        queue.offer(root);
        while (!queue.isEmpty()) {
            HuffmanNode node = queue.poll();
            result.add(node);
            if (!node.isLeaf()) {
                queue.offer(node.getLeft());
                queue.offer(node.getRight());
            }
        }
        return result;
    }
}
