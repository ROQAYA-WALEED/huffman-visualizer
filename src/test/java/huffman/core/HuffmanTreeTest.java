package huffman.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import static org.junit.jupiter.api.Assertions.*;

class HuffmanTreeTest {

    @Test
    void emptyTextGivesEmptyTree() {
        HuffmanTree tree = new HuffmanTree(FrequencyTable.fromText(""));
        assertTrue(tree.isEmpty());
        assertTrue(tree.getCodes().isEmpty());
        assertEquals(0, tree.encodedBits());
        assertEquals("", TextCodec.encode("", tree));
        assertEquals("", TextCodec.decode("", tree));
    }

    @Test
    void singleSymbolGetsCodeZero() {
        HuffmanTree tree = new HuffmanTree(FrequencyTable.fromText("aaaa"));
        assertEquals("0", tree.getCode('a'));
        assertEquals(4, tree.encodedBits());
        assertEquals("0000", TextCodec.encode("aaaa", tree));
        assertEquals("aaaa", TextCodec.decode("0000", tree));
        assertTrue(tree.getSteps().isEmpty());
    }

    @Test
    void textbookExampleAbracadabra() {
        HuffmanTree tree = new HuffmanTree(FrequencyTable.fromText("abracadabra"));
        // a=5 b=2 r=2 c=1 d=1 -> optimal total is 23 bits
        assertEquals(23, tree.encodedBits());
        assertEquals(1, tree.getCode('a').length());
        assertEquals(4, tree.getSteps().size());          // n - 1 merges
        assertEquals(11, tree.getRoot().getFrequency());
    }

    @ParameterizedTest
    @ValueSource(strings = {"hello world", "mississippi", "ab", "aab", "abracadabra",
            "The quick brown fox jumps over the lazy dog.",
            "مرحبا بالعالم", "Ünïcödé çhàrs ✓ 😀😀😀 🎉", "line1\nline2\r\n\ttabbed", "\0\0x"})
    void roundTripAndProperties(String text) {
        FrequencyTable table = FrequencyTable.fromText(text);
        HuffmanTree tree = new HuffmanTree(table);
        String bits = TextCodec.encode(text, tree);
        assertEquals(text, TextCodec.decode(bits, tree));
        assertEquals(tree.encodedBits(), bits.length());
        assertPrefixFree(tree.getCodes());
        assertEquals(optimalCost(table), tree.encodedBits(), "Huffman cost must be optimal");
        // Average length lies between entropy and entropy + 1.
        assertTrue(tree.averageCodeLength() >= table.entropy() - 1e-9);
        assertTrue(tree.averageCodeLength() < table.entropy() + 1 + 1e-9);
        assertEquals(table.getDistinct() - 1, Math.max(0, tree.getSteps().size()));
    }

    @Test
    void sameInputAlwaysGivesSameCodes() {
        String text = "aabbccddeeff";                      // many ties
        Map<Integer, String> first = new HuffmanTree(FrequencyTable.fromText(text)).getCodes();
        for (int i = 0; i < 20; i++) {
            assertEquals(first, new HuffmanTree(FrequencyTable.fromText(text)).getCodes());
        }
    }

    @Test
    void fibonacciFrequenciesMakeADeepTree() {
        FrequencyTable table = new FrequencyTable(SymbolKind.BYTES);
        long a = 1, b = 1;
        for (int s = 0; s < 40; s++) {
            table.add(s, a);
            long next = a + b;
            a = b;
            b = next;
        }
        HuffmanTree tree = new HuffmanTree(table);
        assertEquals(39, tree.height());                   // the most skewed tree possible
        assertPrefixFree(tree.getCodes());
    }

    @Test
    void levelOrderVisitsEveryNodeOnce() {
        HuffmanTree tree = new HuffmanTree(FrequencyTable.fromText("abracadabra"));
        List<HuffmanNode> nodes = tree.levelOrder();
        assertEquals(2 * 5 - 1, nodes.size());             // n leaves -> 2n - 1 nodes
        assertSame(tree.getRoot(), nodes.get(0));
    }

    @Test
    void buildStepsAlwaysTakeTheTwoSmallest() {
        HuffmanTree tree = new HuffmanTree(FrequencyTable.fromText("this is an example of a huffman tree"));
        for (HuffmanTree.BuildStep step : tree.getSteps()) {
            List<HuffmanNode> q = step.getQueueBefore();
            assertSame(q.get(0), step.getLeft());
            assertSame(q.get(1), step.getRight());
            assertEquals(step.getLeft().getFrequency() + step.getRight().getFrequency(),
                    step.getParent().getFrequency());
        }
    }

    @Test
    void decodeRejectsBadBits() {
        HuffmanTree tree = new HuffmanTree(FrequencyTable.fromText("abc"));
        assertThrows(IllegalArgumentException.class, () -> TextCodec.decode("012", tree));
        String code = tree.getCodes().values().stream().filter(c -> c.length() > 1).findFirst().orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> TextCodec.decode(code.substring(0, 1), tree));
    }

    @Test
    void symbolsHelpers() {
        assertEquals("01000001", Symbols.toBinary8(65));
        assertEquals("11001000", Symbols.toBinary8(200));     // used to return ""
        assertEquals("␣", Symbols.label(' ', false));
        assertEquals("0x00", Symbols.label(0, true));
        assertEquals("م", Symbols.label('م', false));
        assertEquals(16, Symbols.originalBitLength('م', false));
        assertThrows(IllegalArgumentException.class, () -> Symbols.toBinary8(300)); // used to loop forever
    }

    private static void assertPrefixFree(Map<Integer, String> codes) {
        for (String x : codes.values()) {
            for (String y : codes.values()) {
                if (x != y) {
                    assertFalse(y.startsWith(x), x + " is a prefix of " + y);
                }
            }
        }
    }

    /** Optimal cost = sum of all merged weights (computed with Java's own PriorityQueue). */
    private static long optimalCost(FrequencyTable table) {
        if (table.getDistinct() <= 1) {
            return table.getTotal();
        }
        PriorityQueue<Long> pq = new PriorityQueue<>(table.getCounts().values());
        long cost = 0;
        while (pq.size() > 1) {
            long merged = pq.poll() + pq.poll();
            cost += merged;
            pq.add(merged);
        }
        return cost;
    }
}
