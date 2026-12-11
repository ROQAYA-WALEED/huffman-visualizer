package huffman.cli;

import huffman.core.HuffmanFileCompressor;

import java.io.File;
import java.io.IOException;

/**
 * Command-line use, handy for testing and scripts:
 * <pre>
 *   java -jar huffman-visualizer.jar compress   input.txt  [output.huf]
 *   java -jar huffman-visualizer.jar decompress input.huf  [output]
 * </pre>
 */
public final class CommandLine {

    private CommandLine() {
    }

    /** Returns the process exit code: 0 = success. */
    public static int run(String[] args) {
        if (args.length < 2 || args.length > 3) {
            usage();
            return 2;
        }
        try {
            File input = new File(args[1]);
            if (!input.isFile()) {
                System.err.println("Input file not found: " + input);
                return 1;
            }
            HuffmanFileCompressor.Result r;
            File output;
            switch (args[0]) {
                case "compress":
                    output = new File(args.length == 3 ? args[2] : args[1] + HuffmanFileCompressor.EXTENSION);
                    r = HuffmanFileCompressor.compress(input, output, null);
                    System.out.printf("Compressed %s: %,d -> %,d bytes (%.1f%% saved) in %d ms -> %s%n",
                            input.getName(), r.getOriginalBytes(), r.getCompressedBytes(), r.savedPercent(),
                            r.getMillis(), output);
                    return 0;
                case "decompress":
                    output = args.length == 3 ? new File(args[2])
                            : new File(input.getAbsoluteFile().getParentFile(), HuffmanFileCompressor.readOriginalName(input));
                    if (output.getAbsoluteFile().equals(input.getAbsoluteFile())) {
                        System.err.println("Output would overwrite the input");
                        return 1;
                    }
                    r = HuffmanFileCompressor.decompress(input, output, null);
                    System.out.printf("Decompressed %s: %,d bytes in %d ms -> %s%n",
                            input.getName(), r.getOriginalBytes(), r.getMillis(), output);
                    return 0;
                default:
                    usage();
                    return 2;
            }
        } catch (IOException e) {
            System.err.println("Error: " + e.getMessage());
            return 1;
        }
    }

    private static void usage() {
        System.err.println("Usage:");
        System.err.println("  java -jar huffman-visualizer.jar                         (opens the window)");
        System.err.println("  java -jar huffman-visualizer.jar compress   <file> [out.huf]");
        System.err.println("  java -jar huffman-visualizer.jar decompress <file.huf> [out]");
    }
}
