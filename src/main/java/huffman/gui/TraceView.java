package huffman.gui;

import huffman.trace.TraceStep;

import javax.swing.JComponent;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Draws one {@link TraceStep}: the input with the part being read, every data structure,
 * and the output so far. Highlighted boxes glow for a moment when the step changes.
 */
public final class TraceView extends JComponent implements Scrollable {

    private static final int PAD = 16;
    private static final int GAP = 8;
    private static final int SECTION_GAP = 22;

    private TraceStep step;
    private int[] input = new int[0];
    private final Animator pulse = new Animator();
    private double glow = 1;
    private int contentHeight = 200;

    public void show(TraceStep step, int[] input) {
        this.step = step;
        this.input = input;
        pulse.start(450, t -> {
            glow = t;
            repaint();
        }, null);
        revalidate();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int h = draw(g2, getWidth());
        g2.dispose();
        if (Math.abs(h - contentHeight) > 2) {
            contentHeight = h;
            revalidate();
        }
    }

    /** Draws everything and returns the height used. */
    private int draw(Graphics2D g2, int width) {
        int y = PAD;
        if (step == null) {
            g2.setColor(Theme.textSecondary());
            g2.setFont(Theme.font(14f, Font.PLAIN));
            g2.drawString("Type some text at the top to start.", PAD, y + 20);
            return 60;
        }
        // Input.
        y = title(g2, "Input" + (input.length >= huffman.trace.Tracer.MAX_SYMBOLS ? " (first "
                + huffman.trace.Tracer.MAX_SYMBOLS + " characters)" : ""), y);
        int x = PAD;
        int tile = 30;
        for (int i = 0; i < input.length; i++) {
            if (x + tile > width - PAD) {
                x = PAD;
                y += tile + 18;
            }
            boolean active = i >= step.inputFrom() && i < step.inputTo();
            boolean done = i < step.inputDone();
            Color fill = active ? Theme.accent() : done ? Theme.mix(Theme.card(), Theme.series(), 0.35f)
                    : Theme.mix(Theme.card(), Theme.textSecondary(), 0.12f);
            if (active) {
                halo(g2, x, y, tile, tile);
            }
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Double(x, y, tile, tile, 8, 8));
            g2.setFont(Theme.font(15f, Font.BOLD));
            String s = huffman.core.Symbols.label(input[i], false);
            fitFont(g2, s, tile - 4, 15f);
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(active ? Theme.onFill() : done ? Theme.text() : Theme.textSecondary());
            g2.drawString(s, x + (tile - fm.stringWidth(s)) / 2, y + (tile + fm.getAscent() - fm.getDescent()) / 2);
            g2.setFont(Theme.font(10f, Font.PLAIN));
            g2.setColor(Theme.textSecondary());
            String idx = String.valueOf(i);
            g2.drawString(idx, x + (tile - g2.getFontMetrics().stringWidth(idx)) / 2, y + tile + 12);
            x += tile + 4;
        }
        y += tile + 18 + SECTION_GAP;

        // Data structures.
        for (TraceStep.Panel panel : step.panels()) {
            y = title(g2, panel.title() + "   (" + panel.cells().size() + ")", y);
            if (panel.cells().isEmpty()) {
                g2.setFont(Theme.font(13f, Font.ITALIC));
                g2.setColor(Theme.textSecondary());
                g2.drawString("empty", PAD, y + 14);
                y += 22 + SECTION_GAP;
                continue;
            }
            y = panel.kind() == TraceStep.Kind.HEAP ? drawHeap(g2, panel.cells(), y, width)
                    : drawBoxes(g2, panel.kind(), panel.cells(), y, width);
            y += SECTION_GAP;
        }

        // Output.
        y = title(g2, "Output (" + step.output().size() + ")", y);
        if (step.output().isEmpty()) {
            g2.setFont(Theme.font(13f, Font.ITALIC));
            g2.setColor(Theme.textSecondary());
            g2.drawString("nothing yet", PAD, y + 14);
            y += 22;
        } else {
            List<String> out = step.output();
            x = PAD;
            int rowH = 46;
            for (int i = 0; i < out.size(); i++) {
                String[] parts = out.get(i).split("\n", 2);
                g2.setFont(Theme.mono(14).deriveFont(Font.BOLD));
                int w = Math.max(g2.getFontMetrics().stringWidth(parts[0]),
                        parts.length > 1 ? g2.getFontMetrics(Theme.font(11f, Font.PLAIN)).stringWidth(parts[1]) : 0) + 16;
                if (x + w > width - PAD) {
                    x = PAD;
                    y += rowH + GAP;
                }
                boolean fresh = step.outputNew() && i == out.size() - 1;
                cell(g2, x, y, w, rowH, parts[0], parts.length > 1 ? parts[1] : "", fresh, true);
                x += w + 4;
            }
            y += rowH;
        }
        return y + PAD;
    }

    private int title(Graphics2D g2, String text, int y) {
        g2.setFont(Theme.font(13f, Font.BOLD));
        g2.setColor(Theme.textSecondary());
        g2.drawString(text.toUpperCase(), PAD, y + 12);
        return y + 22;
    }

    private void halo(Graphics2D g2, double x, double y, double w, double h) {
        double grow = 3 + 5 * (1 - glow);
        g2.setColor(Theme.withAlpha(Theme.accent(), (float) (0.25 + 0.35 * (1 - glow))));
        g2.fill(new RoundRectangle2D.Double(x - grow, y - grow, w + 2 * grow, h + 2 * grow, 12, 12));
    }

    private static void fitFont(Graphics2D g2, String s, int width, float size) {
        while (g2.getFontMetrics().stringWidth(s) > width && size > 8) {
            size -= 1;
            g2.setFont(Theme.font(size, Font.BOLD));
        }
    }

    /** One box with a main text and a small text under it. */
    private void cell(Graphics2D g2, double x, double y, double w, double h, String top, String bottom,
                      boolean hi, boolean monoTop) {
        if (hi) {
            halo(g2, x, y, w, h);
        }
        g2.setColor(hi ? Theme.accent() : Theme.mix(Theme.card(), Theme.series(), 0.18f));
        g2.fill(new RoundRectangle2D.Double(x, y, w, h, 10, 10));
        g2.setFont(monoTop ? Theme.mono(14).deriveFont(Font.BOLD) : Theme.font(15f, Font.BOLD));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(hi ? Theme.onFill() : Theme.text());
        g2.drawString(top, (float) (x + (w - fm.stringWidth(top)) / 2), (float) (y + 6 + fm.getAscent()));
        g2.setFont(Theme.font(11f, Font.PLAIN));
        FontMetrics sm = g2.getFontMetrics();
        g2.setColor(hi ? Theme.onFill() : Theme.textSecondary());
        g2.drawString(bottom, (float) (x + (w - sm.stringWidth(bottom)) / 2), (float) (y + h - 7));
    }

    private int drawBoxes(Graphics2D g2, TraceStep.Kind kind, List<TraceStep.Cell> cells, int y, int width) {
        int x = PAD;
        int h = 46;
        int arrow = kind == TraceStep.Kind.LIST ? 26 : 0;
        int indexRow = kind == TraceStep.Kind.ARRAY ? 14 : 0;
        y += indexRow;
        for (int i = 0; i < cells.size(); i++) {
            TraceStep.Cell c = cells.get(i);
            g2.setFont(Theme.font(15f, Font.BOLD));
            int w = Math.max(44, Math.max(g2.getFontMetrics().stringWidth(c.top()),
                    g2.getFontMetrics(Theme.font(11f, Font.PLAIN)).stringWidth(c.bottom())) + 18);
            if (x + w + arrow > width - PAD && x > PAD) {
                x = PAD;
                y += h + GAP + indexRow;
            }
            cell(g2, x, y, w, h, c.top(), c.bottom(), c.highlight(), false);
            if (kind == TraceStep.Kind.ARRAY) {
                g2.setFont(Theme.font(10f, Font.PLAIN));
                g2.setColor(Theme.textSecondary());
                g2.drawString("[" + i + "]", x + 2, y - 3);
            }
            x += w;
            if (kind == TraceStep.Kind.LIST) {
                g2.setColor(Theme.textSecondary());
                g2.setStroke(new BasicStroke(1.6f));
                int ay = y + h / 2;
                g2.draw(new Line2D.Double(x + 4, ay, x + arrow - 5, ay));
                g2.fillPolygon(new int[] {x + arrow - 4, x + arrow - 10, x + arrow - 10}, new int[] {ay, ay - 4, ay + 4}, 3);
                if (i == cells.size() - 1) {
                    g2.setFont(Theme.font(12f, Font.ITALIC));
                    g2.drawString("null", x + arrow, ay + 4);
                }
                x += arrow;
            } else {
                x += GAP;
            }
        }
        return y + h;
    }

    /** An array drawn as a binary tree: the children of index i are 2i+1 and 2i+2. */
    private int drawHeap(Graphics2D g2, List<TraceStep.Cell> cells, int y, int width) {
        int n = cells.size();
        int levels = 32 - Integer.numberOfLeadingZeros(n);
        int levelH = 58;
        double r = 20;
        double[] xs = new double[n];
        double[] ys = new double[n];
        double usable = width - 2 * PAD;
        for (int i = 0; i < n; i++) {
            int level = 31 - Integer.numberOfLeadingZeros(i + 1);
            int pos = i + 1 - (1 << level);
            double slot = usable / (1 << level);
            xs[i] = PAD + slot * (pos + 0.5);
            ys[i] = y + r + level * levelH;
        }
        g2.setStroke(new BasicStroke(2f));
        for (int i = 1; i < n; i++) {
            int p = (i - 1) / 2;
            g2.setColor(Theme.mix(Theme.surface(), Theme.textSecondary(), 0.6f));
            double my = (ys[p] + ys[i]) / 2;
            g2.draw(new CubicCurve2D.Double(xs[p], ys[p] + r, xs[p], my, xs[i], my, xs[i], ys[i] - r));
        }
        for (int i = 0; i < n; i++) {
            TraceStep.Cell c = cells.get(i);
            if (c.highlight()) {
                double gr = r + 4 + 5 * (1 - glow);
                g2.setColor(Theme.withAlpha(Theme.accent(), (float) (0.3 + 0.3 * (1 - glow))));
                g2.fill(new Ellipse2D.Double(xs[i] - gr, ys[i] - gr, 2 * gr, 2 * gr));
            }
            boolean leaf = !c.top().startsWith("{");
            g2.setColor(c.highlight() ? Theme.accent() : leaf ? Theme.series() : Theme.internalNode());
            g2.fill(new Ellipse2D.Double(xs[i] - r, ys[i] - r, 2 * r, 2 * r));
            String label = c.bottom();
            g2.setFont(Theme.font(13f, Font.BOLD));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(c.highlight() || leaf ? Theme.onFill() : Theme.text());
            g2.drawString(label, (float) (xs[i] - fm.stringWidth(label) / 2.0), (float) (ys[i] + (fm.getAscent() - fm.getDescent()) / 2.0));
            g2.setFont(Theme.font(11.5f, Font.PLAIN));
            fm = g2.getFontMetrics();
            String name = c.top();
            g2.setColor(Theme.text());
            g2.drawString(name, (float) (xs[i] - fm.stringWidth(name) / 2.0), (float) (ys[i] + r + 13));
            g2.setColor(Theme.textSecondary());
            g2.setFont(Theme.font(9.5f, Font.PLAIN));
            g2.drawString("[" + i + "]", (float) (xs[i] + r - 2), (float) (ys[i] - r + 4));
        }
        return (int) (y + 2 * r + (levels - 1) * levelH + 16);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(400, contentHeight);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return new Dimension(600, 400);
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        return 24;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? visible.height - 40 : visible.width;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return getParent() != null && getParent().getHeight() > contentHeight;
    }
}
