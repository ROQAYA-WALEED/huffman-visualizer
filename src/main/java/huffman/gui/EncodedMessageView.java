package huffman.gui;

import huffman.core.HuffmanTree;
import huffman.core.Symbols;

import javax.swing.JComponent;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.ToolTipManager;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Shows the text as a row of tiles: each character on top, its Huffman code below.
 * Reading the codes left to right gives the compressed bit stream.
 */
public final class EncodedMessageView extends JComponent implements Scrollable {

    /** We only draw the start of long texts. */
    public static final int MAX_TOKENS = 600;

    private static final int GAP = 6;
    private static final int PAD = 6;

    private final AppState state;
    private final List<int[]> tokens = new ArrayList<>();          // {symbol}
    private final List<Rectangle> boxes = new ArrayList<>();
    private int hover = -1;
    private int layoutWidth = -1;

    public EncodedMessageView(AppState state) {
        this.state = state;
        ToolTipManager.sharedInstance().registerComponent(this);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int i = indexAt(e.getX(), e.getY());
                if (i != hover) {
                    hover = i;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = -1;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int i = indexAt(e.getX(), e.getY());
                if (i >= 0) {
                    Integer symbol = tokens.get(i)[0];
                    state.setSelected(symbol.equals(state.getSelected()) ? null : symbol);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        state.onAnalysis(a -> reload());
        state.onSelection(s -> repaint());
        reload();
    }

    private void reload() {
        tokens.clear();
        String text = state.getAnalysis().text();
        if (text != null) {
            text.codePoints().limit(MAX_TOKENS).forEach(cp -> tokens.add(new int[] {cp}));
        }
        layoutWidth = -1;
        revalidate();
        repaint();
    }

    /** Places the tiles in rows that wrap at the component width. */
    private void layoutTokens(int width) {
        if (width == layoutWidth) {
            return;
        }
        layoutWidth = width;
        boxes.clear();
        if (tokens.isEmpty()) {
            return;
        }
        HuffmanTree tree = state.getAnalysis().tree();
        FontMetrics symbolFm = getFontMetrics(Theme.font(15f, Font.BOLD));
        FontMetrics codeFm = getFontMetrics(Theme.mono(13));
        int h = symbolFm.getHeight() + codeFm.getHeight() + 2 * PAD;
        int x = 0;
        int y = 0;
        for (int[] token : tokens) {
            String label = Symbols.label(token[0], false);
            String code = tree.getCode(token[0]);
            int w = Math.max(symbolFm.stringWidth(label), codeFm.stringWidth(code)) + 2 * PAD + 4;
            if (x > 0 && x + w > width) {
                x = 0;
                y += h + GAP;
            }
            boxes.add(new Rectangle(x, y, w, h));
            x += w + GAP;
        }
    }

    private int indexAt(int x, int y) {
        layoutTokens(getWidth());
        for (int i = 0; i < boxes.size(); i++) {
            if (boxes.get(i).contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        int i = indexAt(e.getX(), e.getY());
        if (i < 0) {
            return null;
        }
        int symbol = tokens.get(i)[0];
        String code = state.getAnalysis().tree().getCode(symbol);
        return "<html><b>" + FrequencyChart.escape(Symbols.label(symbol, false)) + "</b> → <code><b>" + code
                + "</b></code> (" + code.length() + " bits instead of " + Symbols.originalBitLength(symbol, false)
                + ")</html>";
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        layoutTokens(getWidth());
        if (tokens.isEmpty()) {
            g2.setColor(Theme.textSecondary());
            g2.setFont(Theme.font(13f, Font.PLAIN));
            String msg = state.getAnalysis().text() == null
                    ? "The character-by-character view is for typed text. For files, see the table above."
                    : "Type some text to see it encoded.";
            g2.drawString(msg, 4, 20);
            g2.dispose();
            return;
        }
        HuffmanTree tree = state.getAnalysis().tree();
        Integer selected = state.getSelected();
        Font symbolFont = Theme.font(15f, Font.BOLD);
        Font codeFont = Theme.mono(13);
        for (int i = 0; i < boxes.size(); i++) {
            Rectangle r = boxes.get(i);
            int symbol = tokens.get(i)[0];
            boolean isSelected = selected != null && selected == symbol;
            boolean isHover = i == hover;
            g2.setColor(isSelected ? Theme.accent()
                    : isHover ? Theme.mix(Theme.card(), Theme.series(), 0.25f) : Theme.mix(Theme.card(), Theme.series(), 0.1f));
            g2.fill(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 10, 10));

            g2.setFont(symbolFont);
            FontMetrics fm = g2.getFontMetrics();
            String label = Symbols.label(symbol, false);
            g2.setColor(isSelected ? Theme.onFill() : Theme.text());
            g2.drawString(label, r.x + (r.width - fm.stringWidth(label)) / 2, r.y + PAD + fm.getAscent());

            g2.setFont(codeFont);
            FontMetrics cm = g2.getFontMetrics();
            String code = tree.getCode(symbol);
            g2.setColor(isSelected ? Theme.onFill() : Theme.textSecondary());
            g2.drawString(code, r.x + (r.width - cm.stringWidth(code)) / 2, r.y + PAD + fm.getHeight() + cm.getAscent());
        }
        g2.dispose();
    }

    @Override
    public Dimension getPreferredSize() {
        int width = getWidth() > 0 ? getWidth() : 600;
        layoutTokens(width);
        int height = boxes.isEmpty() ? 40 : boxes.get(boxes.size() - 1).y + boxes.get(boxes.size() - 1).height + 4;
        return new Dimension(width, height);
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
        boolean widthChanged = width != getWidth();
        super.setBounds(x, y, width, height);
        if (widthChanged) {
            layoutWidth = -1;
            javax.swing.SwingUtilities.invokeLater(this::revalidate);
        }
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return new Dimension(600, 160);
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        return 20;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? visible.height - 20 : visible.width;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return getParent() != null && getParent().getHeight() > getPreferredSize().height;
    }
}
