package huffman.trace;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Records an algorithm step by step. Subclasses run the real algorithm and call {@link #snap}
 * at every interesting moment; each call saves a copy of the current state.
 */
public abstract class Tracer {

    /** Only the start of long texts is traced, so the number of steps stays readable. */
    public static final int MAX_SYMBOLS = 40;

    private final List<TraceStep> steps = new ArrayList<>();
    protected int inputFrom = -1;
    protected int inputTo = -1;
    protected int inputDone;
    protected final LinkedHashMap<String, String> vars = new LinkedHashMap<>();
    protected final List<String> output = new ArrayList<>();
    private int lastOutputSize;

    public abstract AlgorithmInfo info();

    /** Builds the panels for the current state. */
    protected abstract List<TraceStep.Panel> panels();

    /** Runs the algorithm on the symbols and records it. */
    protected abstract void run(int[] symbols);

    public final List<TraceStep> trace(int[] symbols) {
        steps.clear();
        output.clear();
        vars.clear();
        lastOutputSize = 0;
        inputFrom = inputTo = -1;
        inputDone = 0;
        run(symbols);
        return new ArrayList<>(steps);
    }

    /** The size of the result in bits (for comparing methods). */
    public abstract long encodedBits(int[] symbols);

    protected final void snap(String title, String explanation, String cost, int... lines) {
        boolean isNew = output.size() > lastOutputSize;
        lastOutputSize = output.size();
        steps.add(new TraceStep(title, explanation, cost, lines, inputFrom, inputTo, inputDone,
                panels(), new LinkedHashMap<>(vars), new ArrayList<>(output), isNew));
    }

    protected static String q(String s) {
        return "\"" + s + "\"";
    }

    protected static String label(int symbol) {
        return huffman.core.Symbols.label(symbol, false);
    }

    protected static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
