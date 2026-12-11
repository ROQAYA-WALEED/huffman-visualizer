package huffman.gui;

import javax.swing.JScrollPane;
import java.awt.Component;

/** A scroll pane without border or background, for use inside cards (stays borderless after a theme switch). */
public final class PlainScroll extends JScrollPane {

    public PlainScroll(Component view) {
        super(view);
        getVerticalScrollBar().setUnitIncrement(24);
        getHorizontalScrollBar().setUnitIncrement(24);
    }

    @Override
    public void updateUI() {
        super.updateUI();
        setBorder(null);
        setViewportBorder(null);
        setOpaque(false);
        if (getViewport() != null) {
            getViewport().setOpaque(false);
        }
    }
}
