package huffman.gui;

import huffman.core.FrequencyTable;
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
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Animated bar chart: one bar per symbol, height = how many times it appears.
 * Hover a bar for details, click it to select the symbol in every view.
 */
public final class FrequencyChart extends JComponent implements Scrollable {

    public enum Sort { BY_FREQUENCY, BY_SYMBOL }

    private static final int LEFT = 52;
    private static final int RIGHT = 16;
    private static final int TOP = 26;
    private static final int BOTTOM = 40;
    private static final int MIN_SLOT = 18;

    private final AppState state;
    private final Animator animator = new Animator();
    private List<int[]> bars = new ArrayList<>();      // each item: {symbol}
    private List<Long> counts = new ArrayList<>();
    private Sort sort = Sort.BY_FREQUENCY;
    private double grow = 1;                            // 0..1 animation progress
    private int hover = -1;

    public FrequencyChart(AppState state) {
        this.state = state;
        ToolTipManager.sharedInstance().registerComponent(this);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int index = indexAt(e.getX(), e.getY());
                if (index != hover) {
                    hover = index;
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
                int index = indexAt(e.getX(), e.getY());
                if (index >= 0) {
                    int symbol = bars.get(index)[0];
                    state.setSelected(Integer.valueOf(symbol).equals(state.getSelected()) ? null : symbol);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        state.onAnalysis(a -> reload(true));
        state.onSelection(s -> repaint());
        reload(false);
    }

    public void setSort(Sort sort) {
        this.sort = sort;
        reload(true);
    }

    private void reload(boolean animate) {
        FrequencyTable table = state.getAnalysis().table();
        List<Map.Entry<Integer, Long>> entries = new ArrayList<>(table.getCounts().entrySet());
        if (sort == Sort.BY_FREQUENCY) {
            entries.sort(Comparator.comparing((Map.Entry<Integer, Long> e) -> e.getValue()).reversed()
                    .thenComparing(Map.Entry::getKey));
        }
        bars = new ArrayList<>();
        counts = new ArrayList<>();
        for (Map.Entry<Integer, Long> e : entries) {
            bars.add(new int[] {e.getKey()});
            counts.add(e.getValue());
        }
        hover = -1;
        revalidate();
        if (animate) {
            animator.start(750, t -> {
                grow = t;
                repaint();
            }, null);
        } else {
            grow = 1;
            repaint();
        }
    }

    private long maxCount() {
        long max = 1;
        for (long c : counts) {
            max = Math.max(max, c);
        }
        return max;
    }

    private double slotWidth() {
        if (bars.isEmpty()) {
            return MIN_SLOT;
        }
        double available = getWidth() - LEFT - RIGHT;
        return Math.max(MIN_SLOT, Math.min(64, available / bars.size()));
    }

    private int indexAt(int x, int y) {
        if (x < LEFT || y < TOP || y > getHeight() - BOTTOM + 30) {
            return -1;
        }
        int index = (int) ((x - LEFT) / slotWidth());
        return index >= 0 && index < bars.size() ? index : -1;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        int index = indexAt(e.getX(), e.getY());
        if (index < 0) {
            return null;
        }
        Analysis a = state.getAnalysis();
        int symbol = bars.get(index)[0];
        long count = counts.get(index);
        HuffmanTree tree = a.tree();
        String code = tree.getCode(symbol);
        return "<html><b style='font-size:14px'>" + escape(Symbols.label(symbol, a.isBytes())) + "</b> &nbsp;"
                + Symbols.describe(symbol, a.isBytes()) + "<br>"
                + "Appears <b>" + Format.number(count) + "</b> times ("
                + Format.percent(100.0 * count / a.table().getTotal()) + ")<br>"
                + "Huffman code: <code><b>" + code + "</b></code> (" + code.length() + " bit"
                + (code.length() == 1 ? "" : "s") + " instead of "
                + Symbols.originalBitLength(symbol, a.isBytes()) + ")</html>";
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int w = getWidth();
        int h = getHeight();
        int plotBottom = h - BOTTOM;
        int plotHeight = plotBottom - TOP;

        if (bars.isEmpty()) {
            g2.setColor(Theme.textSecondary());
            g2.setFont(Theme.font(14f, Font.PLAIN));
            String msg = "Type some text above to see how often each character appears.";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
            g2.dispose();
            return;
        }

        long max = maxCount();
        long step = niceStep(max);
        long axisMax = ((max + step - 1) / step) * step;

        // Grid lines and y-axis labels.
        g2.setFont(Theme.font(11f, Font.PLAIN));
        FontMetrics small = g2.getFontMetrics();
        for (long v = 0; v <= axisMax; v += step) {
            int y = plotBottom - (int) Math.round((double) v / axisMax * plotHeight);
            g2.setColor(v == 0 ? Theme.border() : Theme.grid());
            g2.drawLine(LEFT, y, w - RIGHT, y);
            g2.setColor(Theme.textSecondary());
            String label = Format.number(v);
            g2.drawString(label, LEFT - 8 - small.stringWidth(label), y + small.getAscent() / 2 - 1);
        }

        double slot = slotWidth();
        double barWidth = Math.max(4, Math.min(slot - 4, slot * 0.72));   // keep a surface gap between bars
        Integer selected = state.getSelected();
        boolean bytes = state.getAnalysis().isBytes();

        // Which bars get a number on top: the 3 tallest, the hovered one and the selected one.
        List<Integer> labelled = new ArrayList<>();
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < bars.size(); i++) {
            order.add(i);
        }
        order.sort((x, y) -> Long.compare(counts.get(y), counts.get(x)));
        for (int i = 0; i < Math.min(3, order.size()); i++) {
            labelled.add(order.get(i));
        }

        Font labelFont = Theme.font(slot >= 26 ? 13f : 11f, Font.PLAIN);
        for (int i = 0; i < bars.size(); i++) {
            int symbol = bars.get(i)[0];
            double delay = bars.size() <= 1 ? 0 : 0.35 * i / (bars.size() - 1);
            double local = Math.max(0, Math.min(1, (grow - delay) / 0.65));
            double eased = Animator.easeOut(local);
            double fullHeight = (double) counts.get(i) / axisMax * plotHeight;
            double barHeight = Math.max(counts.get(i) > 0 ? 2 : 0, fullHeight * eased);
            double x = LEFT + i * slot + (slot - barWidth) / 2;
            double y = plotBottom - barHeight;

            boolean isSelected = selected != null && selected == symbol;
            boolean isHover = i == hover;
            g2.setColor(isSelected ? Theme.accent()
                    : isHover ? Theme.mix(Theme.series(), Theme.text(), 0.25f) : Theme.series());
            // Rounded top (4px), square bottom anchored to the baseline.
            double r = Math.min(8, barWidth);
            g2.fill(new RoundRectangle2D.Double(x, y, barWidth, barHeight, r, r));
            g2.fill(new Rectangle2D.Double(x, y + Math.min(barHeight, r / 2), barWidth,
                    Math.max(0, barHeight - r / 2)));

            // Symbol label under the bar (skip some when bars are thin).
            int every = slot >= 16 ? 1 : (int) Math.ceil(16 / slot);
            if (i % every == 0 || isSelected || isHover) {
                g2.setFont(labelFont);
                FontMetrics fm = g2.getFontMetrics();
                String label = Symbols.label(symbol, bytes);
                if (fm.stringWidth(label) > slot + 6 && !(isSelected || isHover)) {
                    label = "·";
                }
                g2.setColor(isSelected ? Theme.accent() : Theme.text());
                g2.drawString(label, (float) (x + barWidth / 2 - fm.stringWidth(label) / 2.0),
                        plotBottom + fm.getAscent() + 6);
            }

            if ((labelled.contains(i) || isSelected || isHover) && eased > 0.6) {
                g2.setFont(Theme.font(11.5f, Font.BOLD));
                FontMetrics fm = g2.getFontMetrics();
                String value = Format.number(counts.get(i));
                g2.setColor(Theme.text());
                g2.drawString(value, (float) (x + barWidth / 2 - fm.stringWidth(value) / 2.0), (float) (y - 5));
            }
        }
        g2.dispose();
    }

    /** A round step for the y axis (1, 2, 5, 10, 20, 50...). */
    private static long niceStep(long max) {
        long target = Math.max(1, max / 4);
        long magnitude = 1;
        while (magnitude * 10 <= target) {
            magnitude *= 10;
        }
        for (long m : new long[] {1, 2, 5, 10}) {
            if (m * magnitude >= target) {
                return m * magnitude;
            }
        }
        return 10 * magnitude;
    }

    // --- Scrollable: scroll sideways only when there are too many bars to fit.

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(LEFT + RIGHT + bars.size() * MIN_SLOT, 240);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return new Dimension(600, 260);
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        return MIN_SLOT;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        return orientation == SwingConstants.HORIZONTAL ? visible.width - MIN_SLOT : visible.height;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return getParent() != null && getParent().getWidth() >= getPreferredSize().width;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return true;
    }
}
