package huffman.gui;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.function.DoubleUnaryOperator;

/** The usual growth curves (O(1) … O(n²)); the algorithm's own class is drawn bold in orange. */
public final class BigOChart extends JComponent {

    private static final String[] NAMES = {"O(n²)", "O(n log n)", "O(n)", "O(log n)", "O(1)"};
    private static final DoubleUnaryOperator[] F = {
        n -> n * n, n -> n * Math.log(n + 1) / Math.log(2), n -> n, n -> Math.log(n + 1) / Math.log(2), n -> 1
    };

    private String selected = "O(n)";

    public void setSelected(String bigO) {
        selected = bigO;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(300, 150);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int left = 8;
        int labelW = 86;
        int top = 8;
        int w = getWidth() - left - labelW - 6;
        int h = getHeight() - top - 22;
        double maxN = 12;
        double maxY = 40;
        g2.setColor(Theme.border());
        g2.drawLine(left, top + h, left + w, top + h);
        g2.drawLine(left, top, left, top + h);
        g2.setFont(Theme.font(11f, Font.PLAIN));
        g2.setColor(Theme.textSecondary());
        g2.drawString("n →", left + w - 22, top + h + 15);
        double[] labelY = new double[F.length];
        for (int k = 0; k < F.length; k++) {
            Path2D path = new Path2D.Double();
            double endY = 0;
            for (int px = 0; px <= w; px += 2) {
                double n = px / (double) w * maxN;
                double v = Math.min(maxY, F[k].applyAsDouble(n));
                double y = top + h - v / maxY * h;
                if (px == 0) {
                    path.moveTo(left + px, y);
                } else {
                    path.lineTo(left + px, y);
                }
                endY = y;
            }
            boolean on = NAMES[k].equals(selected);
            g2.setColor(on ? Theme.accent() : Theme.withAlpha(Theme.textSecondary(), 0.45f));
            g2.setStroke(new BasicStroke(on ? 3.2f : 1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(path);
            labelY[k] = Math.max(top + 10, Math.min(top + h, endY + 4));
        }
        // labels: keep them at least 15 px apart (curves are ordered from steepest to flattest)
        for (int k = 1; k < F.length; k++) {
            labelY[k] = Math.max(labelY[k], labelY[k - 1] + 15);
        }
        double overflow = labelY[F.length - 1] - (top + h + 4);
        for (int k = F.length - 1; k >= 0 && overflow > 0; k--) {
            labelY[k] -= overflow;
            if (k > 0 && labelY[k - 1] > labelY[k] - 15) {
                overflow = labelY[k - 1] - (labelY[k] - 15);
            } else {
                overflow = 0;
            }
        }
        for (int k = 0; k < F.length; k++) {
            boolean on = NAMES[k].equals(selected);
            g2.setColor(on ? Theme.accent() : Theme.textSecondary());
            g2.setFont(Theme.font(on ? 12.5f : 11f, on ? Font.BOLD : Font.PLAIN));
            g2.drawString(NAMES[k], left + w + 6, (float) labelY[k]);
        }
        g2.dispose();
    }
}
