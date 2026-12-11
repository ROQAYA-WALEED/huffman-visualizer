package huffman.core;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;

/** Reads single bits, most significant bit of each byte first. */
public final class BitInputStream implements AutoCloseable {

    private final InputStream in;
    private int currentByte;
    private int bitsLeft;

    public BitInputStream(InputStream in) {
        this.in = in;
    }

    /** Returns 0 or 1. Throws EOFException if the data ends too early. */
    public int readBit() throws IOException {
        if (bitsLeft == 0) {
            currentByte = in.read();
            if (currentByte == -1) {
                throw new EOFException("The compressed data ended too early (the file is truncated or corrupted)");
            }
            bitsLeft = 8;
        }
        bitsLeft--;
        return (currentByte >> bitsLeft) & 1;
    }

    @Override
    public void close() throws IOException {
        in.close();
    }
}
