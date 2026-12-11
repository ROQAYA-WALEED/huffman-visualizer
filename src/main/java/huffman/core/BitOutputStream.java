package huffman.core;

import java.io.IOException;
import java.io.OutputStream;

/** Writes single bits. Eight bits are packed into one byte, most significant bit first. */
public final class BitOutputStream implements AutoCloseable {

    private final OutputStream out;
    private int currentByte;
    private int bitsInCurrentByte;

    public BitOutputStream(OutputStream out) {
        this.out = out;
    }

    public void writeBit(int bit) throws IOException {
        currentByte = (currentByte << 1) | (bit & 1);
        bitsInCurrentByte++;
        if (bitsInCurrentByte == 8) {
            out.write(currentByte);
            currentByte = 0;
            bitsInCurrentByte = 0;
        }
    }

    /** Writes a code such as "0110". */
    public void writeCode(char[] code) throws IOException {
        for (char c : code) {
            writeBit(c == '1' ? 1 : 0);
        }
    }

    /** Fills the last byte with zeros. The reader knows the real length, so the padding is ignored. */
    public void flush() throws IOException {
        while (bitsInCurrentByte != 0) {
            writeBit(0);
        }
        out.flush();
    }

    @Override
    public void close() throws IOException {
        flush();
        out.close();
    }
}
