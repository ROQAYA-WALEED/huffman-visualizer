package huffman.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class HuffmanFileCompressorTest {

    @TempDir
    Path dir;

    private static void assertRoundTrip(byte[] data) throws IOException {
        byte[] compressed = HuffmanFileCompressor.compress(data);
        assertArrayEquals(data, HuffmanFileCompressor.decompress(compressed));
    }

    @Test
    void emptyData() throws IOException {
        assertRoundTrip(new byte[0]);
    }

    @Test
    void singleByte() throws IOException {
        assertRoundTrip(new byte[] {'a'});
    }

    @Test
    void oneRepeatedByte() throws IOException {         // used to decompress to an empty file
        byte[] data = new byte[10_000];
        Arrays.fill(data, (byte) 'a');
        assertRoundTrip(data);
        assertTrue(HuffmanFileCompressor.compress(data).length < 1400);
    }

    @Test
    void twoSymbols() throws IOException {
        assertRoundTrip("ab".getBytes(StandardCharsets.US_ASCII));
        assertRoundTrip("abbbbbbbbbbbbbbbbbbbbbbb".getBytes(StandardCharsets.US_ASCII));
    }

    @Test
    void manyRandomShortTexts() throws IOException {   // ~half of these used to fail (lost padding bits)
        Random random = new Random(7);
        for (int i = 0; i < 2_000; i++) {
            byte[] data = new byte[1 + random.nextInt(60)];
            for (int j = 0; j < data.length; j++) {
                data[j] = (byte) "abcde".charAt(random.nextInt(5));
            }
            assertRoundTrip(data);
        }
    }

    @Test
    void everyLengthModulo8() throws IOException {      // last byte padded with 0..7 bits
        for (int n = 1; n <= 64; n++) {
            byte[] data = new byte[n];
            for (int i = 0; i < n; i++) {
                data[i] = (byte) (i % 3);
            }
            assertRoundTrip(data);
        }
    }

    @Test
    void allByteValues() throws IOException {
        byte[] data = new byte[256 * 4];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) i;
        }
        assertRoundTrip(data);
    }

    @Test
    void randomBinaryData() throws IOException {
        Random random = new Random(3);
        for (int size : new int[] {1, 7, 8, 9, 1000, 65_536, 300_001}) {
            byte[] data = new byte[size];
            random.nextBytes(data);
            assertRoundTrip(data);
        }
    }

    @Test
    void utf8ArabicAndEmojiText() throws IOException {
        assertRoundTrip("مرحبا بالعالم — Hello 😀 ✓".repeat(50).getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void textActuallyGetsSmaller() throws IOException {
        byte[] data = "the quick brown fox jumps over the lazy dog. ".repeat(2000).getBytes(StandardCharsets.US_ASCII);
        byte[] compressed = HuffmanFileCompressor.compress(data);
        assertTrue(compressed.length < data.length * 0.65, "compressed to " + compressed.length);
    }

    @Test
    void severalFilesInOneRunDoNotMix() throws IOException {   // old code kept codes in static fields
        List<byte[]> inputs = new ArrayList<>();
        inputs.add("aaaaabbbcc".getBytes(StandardCharsets.US_ASCII));
        inputs.add("xyz".getBytes(StandardCharsets.US_ASCII));
        inputs.add("hello world".getBytes(StandardCharsets.US_ASCII));
        List<byte[]> compressed = new ArrayList<>();
        for (byte[] in : inputs) {
            compressed.add(HuffmanFileCompressor.compress(in));
        }
        for (int i = 0; i < inputs.size(); i++) {
            assertArrayEquals(inputs.get(i), HuffmanFileCompressor.decompress(compressed.get(i)));
        }
    }

    @Test
    void realFilesAndProgress() throws IOException {
        Path input = dir.resolve("report.txt");
        byte[] data = "Data structures are fun!\n".repeat(10_000).getBytes(StandardCharsets.UTF_8);
        Files.write(input, data);
        File packed = dir.resolve("report.huf").toFile();
        File unpacked = dir.resolve("out.txt").toFile();
        double[] last = {0};
        HuffmanFileCompressor.Result r = HuffmanFileCompressor.compress(input.toFile(), packed, f -> {
            assertTrue(f >= last[0] - 1e-9, "progress must not go backwards");
            last[0] = f;
        });
        assertEquals(1.0, last[0], 1e-9);
        assertEquals(data.length, r.getOriginalBytes());
        assertEquals(packed.length(), r.getCompressedBytes());
        assertTrue(r.savedPercent() > 30);
        assertEquals("report.txt", HuffmanFileCompressor.readOriginalName(packed));

        HuffmanFileCompressor.decompress(packed, unpacked, null);
        assertArrayEquals(data, Files.readAllBytes(unpacked.toPath()));
    }

    @Test
    void rejectsFileThatIsNotOurs() {
        byte[] junk = "just a normal text file".getBytes(StandardCharsets.US_ASCII);
        IOException e = assertThrows(IOException.class, () -> HuffmanFileCompressor.decompress(junk));
        assertTrue(e.getMessage().contains("not a file compressed"));
    }

    @Test
    void rejectsTruncatedFile() throws IOException {
        byte[] compressed = HuffmanFileCompressor.compress("hello hello hello world".repeat(20).getBytes());
        for (int cut : new int[] {2, 10, compressed.length / 2, compressed.length - 1}) {
            byte[] broken = Arrays.copyOf(compressed, cut);
            assertThrows(IOException.class, () -> HuffmanFileCompressor.decompress(broken), "cut at " + cut);
        }
    }

    @Test
    void detectsDamagedData() throws IOException {
        byte[] compressed = HuffmanFileCompressor.compress("hello hello hello world".repeat(20).getBytes());
        compressed[compressed.length - 5] ^= 0x5A;          // flip some bits in the body
        assertThrows(IOException.class, () -> HuffmanFileCompressor.decompress(compressed));
    }

    @Test
    void emptyFileOnDisk() throws IOException {
        Path input = dir.resolve("empty.txt");
        Files.write(input, new byte[0]);
        File packed = dir.resolve("e.huf").toFile();
        File unpacked = dir.resolve("e.txt").toFile();
        HuffmanFileCompressor.compress(input.toFile(), packed, null);
        HuffmanFileCompressor.decompress(packed, unpacked, null);
        assertEquals(0, unpacked.length());
    }

    @Test
    void missingInputFileGivesClearError() {
        File missing = dir.resolve("nope.txt").toFile();
        File out = dir.resolve("nope.huf").toFile();
        assertThrows(IOException.class, () -> HuffmanFileCompressor.compress(missing, out, null));
        assertFalse(out.exists(), "no half-written output should be left");
    }

    @Test
    void cancellationStopsWork() throws IOException {
        Path input = dir.resolve("big.bin");
        Files.write(input, new byte[2_000_000]);
        File out = dir.resolve("big.huf").toFile();
        Thread.currentThread().interrupt();
        try {
            assertThrows(ProgressListener.CancelledException.class,
                    () -> HuffmanFileCompressor.compress(input.toFile(), out, f -> { }));
        } finally {
            Thread.interrupted();                              // clear the flag
        }
        assertFalse(out.exists());
    }

    @Test
    void headerAndTableSizesMatchTheRealFile() throws IOException {
        byte[] data = "hello world".getBytes(StandardCharsets.US_ASCII);
        byte[] compressed = HuffmanFileCompressor.compress(data);
        long expectedPrefix = HuffmanFileCompressor.headerBytes("data") + HuffmanFileCompressor.tableBytes(8);
        HuffmanTree tree = new HuffmanTree(FrequencyTable.fromBytes(data));
        long dataBytes = (tree.encodedBits() + 7) / 8;
        assertEquals(expectedPrefix + dataBytes, compressed.length);
    }
}
