package huffman.gui;

import huffman.core.FrequencyTable;
import huffman.core.HuffmanTree;

import javax.swing.JComponent;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Horizontal bars comparing how many bits the data needs with different codes:
 * original, fixed-length, Huffman, and the entropy (theoretical best).
 */
public final class SizeComparisonChart extends JComponent {

    private static final int ROW = 34;
    private static final int LABEL_WIDTH = 250;

    private final AppState state;
    private final Animator animator = new Animator();
    private double grow = 1;

    public SizeComparisonChart(AppState state) {
        this.state = state;
        state.onAnalysis(a -> animator.start(900, t -> {
            grow = Animator.easeOut(t);
            repaint();
        }, null));
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(500, ROW * 4 + 8);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Analysis a = state.getAnalysis();
        if (a.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        FrequencyTable table = a.table();
        HuffmanTree tree = a.tree();
        long total = table.getTotal();
        int fixedBits = table.fixedLengthBitsPerSymbol();

        String[] labels = {
            a.isBytes() ? "Original (8 bits per byte)" : "Original (UTF-8 text)",
            "Fixed-length code (" + fixedBits + " bit" + (fixedBits == 1 ? "" : "s") + " each)",
            "Huffman code",
            "Entropy (theoretical minimum)"
        };
        double[] values = {
            table.originalBits(),
            (double) fixedBits * total,
            tree.encodedBits(),
            table.entropy() * total
        };
        double max = 1;
        for (double v : values) {
            max = Math.max(max, v);
        }

        int valueWidth = 150;
        int barArea = Math.max(40, getWidth() - LABEL_WIDTH - valueWidth - 10);
        for (int i = 0; i < 4; i++) {
            int y = i * ROW + 4;
            g2.setFont(Theme.font(13f, i == 2 ? Font.BOLD : Font.PLAIN));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(Theme.text());
            g2.drawString(labels[i], 0, y + ROW / 2 + fm.getAscent() / 2 - 3);

            double width = Math.max(2, values[i] / max * barArea * grow);
            g2.setColor(i == 2 ? Theme.accent() : i == 3 ? Theme.withAlpha(Theme.series(), 0.45f) : Theme.series());
            g2.fill(new RoundRectangle2D.Double(LABEL_WIDTH, y + 7, width, ROW - 16, 8, 8));

            String value = Format.number(Math.round(values[i])) + " bits";
            if (i < 3) {
                value += "  (" + Format.percent(100 * values[i] / values[0]) + ")";
            }
            g2.setFont(Theme.font(12.5f, i == 2 ? Font.BOLD : Font.PLAIN));
            g2.setColor(Theme.text());
            g2.drawString(value, (float) (LABEL_WIDTH + width + 8), y + ROW / 2 + fm.getAscent() / 2 - 3);
        }
        g2.dispose();
    }
}
