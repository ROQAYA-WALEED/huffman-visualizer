package huffman.core;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.Map;
import java.util.zip.CRC32;
import java.util.zip.CheckedInputStream;

/**
 * Compresses and decompresses files of any type (text, images, PDFs...) with Huffman coding.
 *
 * <h2>Compressed file format (.huf)</h2>
 * <pre>
 *  4 bytes   magic number "HUF2" (to recognise our files)
 *  UTF       original file name
 *  8 bytes   original size in bytes
 *  4 bytes   CRC-32 checksum of the original data (to detect damaged files)
 *  2 bytes   number of different bytes N (0..256)
 *  N times:  1 byte symbol + 8 bytes count     (the frequency table)
 *  rest      the Huffman codes, packed 8 bits per byte; the last byte is padded with zeros
 * </pre>
 * The decompressor rebuilds exactly the same tree from the frequency table, and it stops after
 * "original size" symbols, so the padding bits are never decoded by mistake.
 */
public final class HuffmanFileCompressor {

    /** "HUF2" in ASCII. */
    public static final int MAGIC = 0x48554632;

    /** The file extension we use for compressed files. */
    public static final String EXTENSION = ".huf";

    private static final int BUFFER = 64 * 1024;

    private HuffmanFileCompressor() {
    }

    /** What a compress or decompress run produced. */
    public static final class Result {
        private final long originalBytes;
        private final long compressedBytes;
        private final long millis;
        private final HuffmanTree tree;
        private final String originalName;

        Result(long originalBytes, long compressedBytes, long millis, HuffmanTree tree, String originalName) {
            this.originalBytes = originalBytes;
            this.compressedBytes = compressedBytes;
            this.millis = millis;
            this.tree = tree;
            this.originalName = originalName;
        }

        public long getOriginalBytes() {
            return originalBytes;
        }

        public long getCompressedBytes() {
            return compressedBytes;
        }

        public long getMillis() {
            return millis;
        }

        public HuffmanTree getTree() {
            return tree;
        }

        public String getOriginalName() {
            return originalName;
        }

        /** Space saved in percent. Negative if the file got bigger. */
        public double savedPercent() {
            return originalBytes == 0 ? 0 : 100.0 * (originalBytes - compressedBytes) / originalBytes;
        }
    }

    /** Size in bytes of the header for a given original file name (magic, name, size, checksum, count). */
    public static long headerBytes(String originalName) {
        int utf = originalName.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
        return 4 + 2 + utf + 8 + 4 + 2;
    }

    /** Size in bytes of the frequency table: 1 byte symbol + 8 bytes count per different byte. */
    public static long tableBytes(int distinct) {
        return 9L * distinct;
    }

    /** Something that can open the input more than once (we read it twice). */
    @FunctionalInterface
    interface Source {
        InputStream open() throws IOException;
    }

    // ------------------------------------------------------------------ files

    public static Result compress(File input, File output, ProgressListener progress) throws IOException {
        long start = System.currentTimeMillis();
        long length = input.length();
        HuffmanTree tree;
        try (OutputStream out = new BufferedOutputStream(new FileOutputStream(output), BUFFER)) {
            tree = compress(() -> new BufferedInputStream(new FileInputStream(input), BUFFER),
                    length, input.getName(), out, progress);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(output.toPath());   // do not leave a broken file behind
            throw e;
        }
        return new Result(length, output.length(), System.currentTimeMillis() - start, tree, input.getName());
    }

    public static Result decompress(File input, File output, ProgressListener progress) throws IOException {
        long start = System.currentTimeMillis();
        Header header;
        try (InputStream in = new BufferedInputStream(new FileInputStream(input), BUFFER);
             OutputStream out = new BufferedOutputStream(new FileOutputStream(output), BUFFER)) {
            header = decompress(in, out, progress);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(output.toPath());
            throw e;
        }
        return new Result(header.originalLength, input.length(), System.currentTimeMillis() - start,
                header.tree, header.originalName);
    }

    /** Reads only the original file name stored in a .huf file. */
    public static String readOriginalName(File input) throws IOException {
        try (InputStream in = new BufferedInputStream(new FileInputStream(input))) {
            return readHeader(new DataInputStream(in)).originalName;
        }
    }

    // ------------------------------------------------------- byte arrays (tests)

    public static byte[] compress(byte[] data) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        compress(() -> new ByteArrayInputStream(data), data.length, "data", out, null);
        return out.toByteArray();
    }

    public static byte[] decompress(byte[] compressed) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        decompress(new ByteArrayInputStream(compressed), out, null);
        return out.toByteArray();
    }

    // ------------------------------------------------------------------ core

    static HuffmanTree compress(Source source, long length, String name, OutputStream rawOut,
                                ProgressListener progress) throws IOException {
        // Pass 1 (first half of the progress bar): count the bytes.
        FrequencyTable table;
        CRC32 checksum = new CRC32();
        try (InputStream in = new CheckedInputStream(source.open(), checksum)) {
            table = FrequencyTable.fromStream(in, scaled(progress, 0.0, 0.5), length);
        }
        HuffmanTree tree = new HuffmanTree(table);

        // Write the header.
        DataOutputStream out = new DataOutputStream(rawOut);
        out.writeInt(MAGIC);
        out.writeUTF(name);
        out.writeLong(table.getTotal());
        out.writeInt((int) checksum.getValue());
        out.writeShort(table.getDistinct());
        for (Map.Entry<Integer, Long> e : table.getCounts().entrySet()) {
            out.writeByte(e.getKey());
            out.writeLong(e.getValue());
        }

        // Look-up table: byte value -> its code as characters '0'/'1'.
        char[][] codeOf = new char[256][];
        for (Map.Entry<Integer, String> e : tree.getCodes().entrySet()) {
            codeOf[e.getKey()] = e.getValue().toCharArray();
        }

        // Pass 2 (second half of the progress bar): replace every byte by its code.
        BitOutputStream bits = new BitOutputStream(out);
        ProgressListener second = scaled(progress, 0.5, 1.0);
        long done = 0;
        try (InputStream in = source.open()) {
            byte[] buffer = new byte[BUFFER];
            int read;
            while ((read = in.read(buffer)) != -1) {
                for (int i = 0; i < read; i++) {
                    char[] code = codeOf[buffer[i] & 0xFF];
                    if (code == null) {
                        throw new IOException("The file changed while it was being compressed");
                    }
                    bits.writeCode(code);
                }
                done += read;
                ProgressListener.report(second, done, length);
            }
        }
        if (done != table.getTotal()) {
            throw new IOException("The file changed while it was being compressed");
        }
        bits.flush();
        return tree;
    }

    static Header decompress(InputStream rawIn, OutputStream out, ProgressListener progress) throws IOException {
        DataInputStream in = new DataInputStream(rawIn);
        Header header = readHeader(in);
        HuffmanNode root = header.tree.getRoot();
        long total = header.originalLength;
        if (total == 0) {
            return header;
        }

        CRC32 checksum = new CRC32();
        BitInputStream bits = new BitInputStream(in);
        for (long written = 0; written < total; written++) {
            HuffmanNode node = root;
            if (node.isLeaf()) {
                bits.readBit();                    // single-symbol file: each symbol is one bit
            }
            while (!node.isLeaf()) {               // walk down: 0 = left, 1 = right
                node = bits.readBit() == 0 ? node.getLeft() : node.getRight();
            }
            out.write(node.getSymbol());
            checksum.update(node.getSymbol());
            if ((written & 0xFFFF) == 0) {
                ProgressListener.report(progress, written, total);
            }
        }
        ProgressListener.report(progress, total, total);
        out.flush();
        if ((int) checksum.getValue() != header.checksum) {
            throw new IOException("The compressed file is corrupted (checksum does not match)");
        }
        return header;
    }

    static final class Header {
        String originalName;
        long originalLength;
        int checksum;
        HuffmanTree tree;
    }

    private static Header readHeader(DataInputStream in) throws IOException {
        Header h = new Header();
        try {
            if (in.readInt() != MAGIC) {
                throw new IOException("This is not a file compressed by this program (wrong header)");
            }
            h.originalName = in.readUTF();
            h.originalLength = in.readLong();
            h.checksum = in.readInt();
            int distinct = in.readUnsignedShort();
            if (h.originalLength < 0 || distinct > 256) {
                throw new IOException("The compressed file is corrupted (bad header)");
            }
            FrequencyTable table = new FrequencyTable(SymbolKind.BYTES);
            for (int i = 0; i < distinct; i++) {
                int symbol = in.readUnsignedByte();
                long count = in.readLong();
                if (count <= 0 || table.getCount(symbol) != 0) {
                    throw new IOException("The compressed file is corrupted (bad frequency table)");
                }
                table.add(symbol, count);
            }
            if (table.getTotal() != h.originalLength) {
                throw new IOException("The compressed file is corrupted (sizes do not match)");
            }
            h.tree = new HuffmanTree(table);
            return h;
        } catch (EOFException e) {
            throw new EOFException("The compressed file is truncated or corrupted");
        }
    }

    /** Maps progress 0..1 of a sub-task onto the range [from, to] of the whole task. */
    private static ProgressListener scaled(ProgressListener p, double from, double to) {
        return p == null ? null : f -> p.onProgress(from + f * (to - from));
    }
}
