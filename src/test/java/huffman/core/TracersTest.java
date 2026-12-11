package huffman.core;

import huffman.trace.HuffmanTracer;
import huffman.trace.LzwTracer;
import huffman.trace.RleTracer;
import huffman.trace.TraceStep;
import huffman.trace.Tracer;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TracersTest {

    @ParameterizedTest
    @ValueSource(strings = {"", "a", "zzzz", "ab", "abracadabra", "aaabbbcccd", "TOBEORNOTTOBEORTOBEORNOT",
            "مرحبا بالعالم", "😀😀🎉 x"})
    void tracesAreConsistent(String text) {
        int[] in = text.codePoints().toArray();
        for (Tracer t : new Tracer[] {new HuffmanTracer(), new RleTracer(), new LzwTracer()}) {
            List<TraceStep> steps = t.trace(in);
            assertFalse(steps.isEmpty());
            int lines = t.info().code().length;
            for (TraceStep s : steps) {
                for (int line : s.lines()) {
                    assertTrue(line >= 0 && line < lines, t.info().name() + " bad line " + line);
                }
                assertNotNull(s.title());
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "zzzz", "abracadabra", "aabbccddeeff", "مرحبا بالعالم"})
    void huffmanTracerMatchesRealTree(String text) {
        HuffmanTracer t = new HuffmanTracer();
        t.trace(text.codePoints().toArray());
        assertEquals(new HuffmanTree(FrequencyTable.fromText(text)).getCodes(), t.lastCodes());
    }

    @ParameterizedTest
    @ValueSource(strings = {"abracadabra", "TOBEORNOTTOBEORTOBEORNOT", "aaabbbcccd"})
    void outputsMatchTheRealAlgorithms(String text) {
        int[] in = text.codePoints().toArray();
        List<TraceStep> rle = new RleTracer().trace(in);
        assertEquals(RunLengthEncoding.encode(in).size(), rle.get(rle.size() - 1).output().size());
        List<TraceStep> lzw = new LzwTracer().trace(in);
        List<String> out = lzw.get(lzw.size() - 1).output();
        List<Integer> codes = LzwCompression.encode(in).codes();
        assertEquals(codes.size(), out.size());
        for (int i = 0; i < codes.size(); i++) {
            assertTrue(out.get(i).startsWith(codes.get(i) + "\n"));
        }
    }
}
