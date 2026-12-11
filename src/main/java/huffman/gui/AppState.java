package huffman.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Shared state of the app: the current analysis and the selected symbol.
 * Views listen to it, so clicking a bar, a tree leaf or a table row highlights the
 * same symbol everywhere.
 */
public final class AppState {

    private Analysis analysis = Analysis.ofText("");
    private Integer selected;
    private final List<Consumer<Analysis>> analysisListeners = new ArrayList<>();
    private final List<Consumer<Integer>> selectionListeners = new ArrayList<>();

    public Analysis getAnalysis() {
        return analysis;
    }

    public void setAnalysis(Analysis analysis) {
        this.analysis = analysis;
        this.selected = null;
        analysisListeners.forEach(l -> l.accept(analysis));
        selectionListeners.forEach(l -> l.accept(null));
    }

    /** The selected symbol, or null. */
    public Integer getSelected() {
        return selected;
    }

    public void setSelected(Integer symbol) {
        if (Objects.equals(symbol, selected)) {
            return;
        }
        selected = symbol;
        selectionListeners.forEach(l -> l.accept(symbol));
    }

    public void onAnalysis(Consumer<Analysis> listener) {
        analysisListeners.add(listener);
    }

    public void onSelection(Consumer<Integer> listener) {
        selectionListeners.add(listener);
    }
}
