package huffman.trace;

import java.util.LinkedHashMap;
import java.util.List;

/**
 * One frame of a step-by-step walkthrough: what the algorithm is doing right now.
 *
 * @param title       short name of the step
 * @param explanation what happens and why (simple HTML allowed: &lt;b&gt;)
 * @param cost        cost of this step, e.g. "O(log n)"
 * @param lines       code lines running now (0-based)
 * @param inputFrom   start of the highlighted part of the input (or -1)
 * @param inputTo     end (exclusive) of the highlighted part
 * @param inputDone   how many input symbols are already handled
 * @param panels      the data structures and their content
 * @param variables   variable name → value
 * @param output      the output so far
 * @param outputNew   the last output item was just added
 */
public record TraceStep(String title, String explanation, String cost, int[] lines,
                        int inputFrom, int inputTo, int inputDone, List<Panel> panels,
                        LinkedHashMap<String, String> variables, List<String> output, boolean outputNew) {

    /** How a data structure is drawn. */
    public enum Kind {
        /** key → value boxes (hash map, tree map). */
        MAP,
        /** boxes with their index above (array list). */
        ARRAY,
        /** boxes joined by arrows (linked list). */
        LIST,
        /** an array drawn as a binary tree (binary heap). */
        HEAP
    }

    /** One box: a main text and a small text under it. */
    public record Cell(String top, String bottom, boolean highlight) {
    }

    /** A data structure: a title, how to draw it, and its boxes. */
    public record Panel(String title, Kind kind, List<Cell> cells) {
    }
}
