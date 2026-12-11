package huffman.trace;

import huffman.core.RunLengthEncoding;
import huffman.ds.SinglyLinkedList;

import java.util.ArrayList;
import java.util.List;

/** Run-Length Encoding, step by step. */
public final class RleTracer extends Tracer {

    private static final AlgorithmInfo INFO = new AlgorithmInfo(
        "Run-Length Encoding (RLE)",
        "Replaces a <b>run</b> of the same symbol (like <i>aaaa</i>) with the symbol once and how many times it "
            + "repeats (<i>4a</i>). Very simple and fast, but it only helps when the data has long repeats.",
        new String[] {
            "Start at the first symbol.",
            "Count how many times the same symbol repeats right after it.",
            "Save the pair (symbol, count) at the end of a linked list.",
            "Jump over the whole run and continue.",
            "Write every run as count + symbol."
        },
        new String[][] {
            {"Look at each symbol", "O(n)"},
            {"Add a run to the list (addLast)", "O(1)"},
            {"Write the output", "O(number of runs)"},
            {"Total", "O(n)"}
        },
        "O(n)",
        "O(r): one list node per run",
        new String[] {
            "<b>SinglyLinkedList</b> (ours): the runs, added at the tail in O(1)",
            "Best case: <i>aaaaaaaa</i> becomes one run. Worst case: <i>abcdef</i>, every run has length 1 "
                + "and the output is bigger than the input."
        },
        new String[] {
            "SinglyLinkedList<Run> runs = new SinglyLinkedList<>();",
            "int i = 0;",
            "while (i < text.length) {",
            "    int c = text[i];",
            "    int count = 1;",
            "    while (i + count < text.length && text[i + count] == c)",
            "        count++;                         // the run grows",
            "    runs.addLast(new Run(c, count));     // O(1)",
            "    i += count;                          // skip the run",
            "}",
            "",
            "for (Run r : runs)",
            "    out.append(r.count).append(r.symbol);",
        });

    private final SinglyLinkedList<RunLengthEncoding.Run> runs = new SinglyLinkedList<>();
    private int hiRun = -1;

    @Override
    public AlgorithmInfo info() {
        return INFO;
    }

    @Override
    protected List<TraceStep.Panel> panels() {
        List<TraceStep.Cell> cells = new ArrayList<>();
        int k = 0;
        for (RunLengthEncoding.Run r : runs) {
            cells.add(new TraceStep.Cell(label(r.symbol()), "× " + r.count(), k++ == hiRun));
        }
        return List.of(new TraceStep.Panel("Runs (our SinglyLinkedList: head → … → tail)", TraceStep.Kind.LIST, cells));
    }

    @Override
    protected void run(int[] text) {
        while (!runs.isEmpty()) {
            runs.removeFirst();
        }
        hiRun = -1;
        int n = text.length;
        snap("Start", "An empty <b>linked list</b> will hold the runs. <b>i</b> points at the first symbol.", "O(1)", 0, 1);
        int i = 0;
        while (i < n) {
            int c = text[i];
            int count = 1;
            inputFrom = i;
            inputTo = i + 1;
            inputDone = i;
            hiRun = -1;
            vars.put("i", String.valueOf(i));
            vars.put("c", "'" + label(c) + "'");
            vars.put("count", "1");
            snap("New run of '" + label(c) + "'", "A new run starts at position " + i + " with <b>'" + esc(label(c))
                    + "'</b>.", "O(1)", 2, 3, 4);
            while (i + count < n && text[i + count] == c && count < RunLengthEncoding.MAX_RUN) {
                count++;
                inputTo = i + count;
                vars.put("count", String.valueOf(count));
                snap("Same symbol again", "The next symbol is also <b>'" + esc(label(c)) + "'</b>, so the run grows to <b>"
                        + count + "</b>.", "O(1)", 5, 6);
            }
            runs.addLast(new RunLengthEncoding.Run(c, count));
            hiRun = runs.size() - 1;
            vars.put("runs.size()", String.valueOf(runs.size()));
            snap("Save the run", (i + count < n ? "The next symbol is different, so the run ends. " : "The text ends, so the run ends. ")
                    + "Add <b>(" + esc(label(c)) + ", " + count + ")</b> at the <b>tail</b> of the linked list: O(1), "
                    + "because we keep a pointer to the last node.", "O(1)", 7);
            i += count;
            inputDone = i;
            inputFrom = inputTo = -1;
            vars.put("i", String.valueOf(i));
            snap("Skip the run", "Jump forward by " + count + ": <b>i = " + i + "</b>.", "O(1)", 8);
        }
        vars.clear();
        int k = 0;
        for (RunLengthEncoding.Run r : runs) {
            hiRun = k++;
            output.add(r.count() + label(r.symbol()) + "\n" + label(r.symbol()) + " × " + r.count());
            snap("Write run " + k, "Walk the list from the head and write <b>" + r.count() + esc(label(r.symbol()))
                    + "</b>.", "O(1)", 11, 12);
        }
        hiRun = -1;
        long original = 0;
        for (int s : text) {
            original += huffman.core.Symbols.originalBitLength(s, false);
        }
        long bits = RunLengthEncoding.encodedBits(runs, false);
        snap("Done ✓", n == 0 ? "The text is empty." : runs.size() + " runs × (symbol + 8-bit count) = <b>" + bits
                + " bits</b> instead of " + original + (bits > original
                ? ". <b>Bigger!</b> RLE only helps when symbols repeat many times in a row." : "."), "", 11);
    }

    @Override
    public long encodedBits(int[] symbols) {
        return RunLengthEncoding.encodedBits(RunLengthEncoding.encode(symbols), false);
    }
}
