package huffman.core;

import huffman.ds.SinglyLinkedList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class SimpleCompressorsTest {

    private static int[] cps(String s) {
        return s.codePoints().toArray();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "a", "aaaa", "ab", "aaabccddddd", "abracadabra", "TOBEORNOTTOBEORTOBEORNOT",
            "مرحبا مرحبا مرحبا", "😀😀😀🎉🎉", "line\n\nline\r\n", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaab"})
    void roundTrips(String text) {
        int[] in = cps(text);
        assertArrayEquals(in, RunLengthEncoding.decode(RunLengthEncoding.encode(in)));
        assertArrayEquals(in, LzwCompression.decode(LzwCompression.encode(in)));
    }

    @Test
    void rleRuns() {
        SinglyLinkedList<RunLengthEncoding.Run> runs = RunLengthEncoding.encode(cps("aaabcc"));
        assertEquals("[3a -> 1b -> 2c]", runs.toString());
        assertEquals(3 * 16, RunLengthEncoding.encodedBits(runs, false));
    }

    @Test
    void rleSplitsLongRuns() {
        int[] in = new int[300];
        java.util.Arrays.fill(in, 'x');
        SinglyLinkedList<RunLengthEncoding.Run> runs = RunLengthEncoding.encode(in);
        assertEquals(2, runs.size());
        assertEquals(255, runs.getFirst().count());
        assertEquals(45, runs.getLast().count());
        assertArrayEquals(in, RunLengthEncoding.decode(runs));
    }

    @Test
    void lzwLearnsRepeats() {
        LzwCompression.Result r = LzwCompression.encode(cps("abababababababab"));
        assertTrue(r.codes().size() < 16 / 2, "codes: " + r.codes());
        assertEquals(java.util.List.of((int) 'a', (int) 'b'), r.alphabet());
    }

    @Test
    void lzwTrickyCase() {                     // "cScSc": a code used right after it is created
        int[] in = cps("aaaaaaa");
        LzwCompression.Result r = LzwCompression.encode(in);
        assertArrayEquals(in, LzwCompression.decode(r));
    }

    @Test
    void randomInputs() {
        Random random = new Random(11);
        int[] choices = cps("aabbbc😀م");
        for (int i = 0; i < 3000; i++) {
            int[] in = new int[random.nextInt(80)];
            for (int j = 0; j < in.length; j++) {
                in[j] = choices[random.nextInt(choices.length)];
            }
            assertArrayEquals(in, RunLengthEncoding.decode(RunLengthEncoding.encode(in)));
            assertArrayEquals(in, LzwCompression.decode(LzwCompression.encode(in)));
        }
    }

    @Test
    void lzwRejectsBadCode() {
        LzwCompression.Result bad = new LzwCompression.Result(java.util.List.of((int) 'a'), java.util.List.of(5), 1);
        assertThrows(IllegalArgumentException.class, () -> LzwCompression.decode(bad));
    }
}
