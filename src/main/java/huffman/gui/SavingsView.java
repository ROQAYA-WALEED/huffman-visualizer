package huffman.gui;

import javax.swing.JComponent;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/** A big "73.9% smaller" with two bars: size before and after Huffman coding. */
public final class SavingsView extends JComponent {

    private final AppState state;
    private final Animator animator = new Animator();
    private double t = 1;

    public SavingsView(AppState state) {
        this.state = state;
        state.onAnalysis(a -> animator.start(900, x -> {
            t = Animator.easeOut(x);
            repaint();
        }, null));
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(340, 150);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Analysis a = state.getAnalysis();
        if (a.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        long before = a.table().originalBits();
        long after = a.tree().encodedBits();
        double saved = 100.0 * (before - after) / before;

        g2.setFont(Theme.font(46f, Font.BOLD));
        g2.setColor(saved >= 0 ? Theme.accent() : Theme.bad());
        String big = Format.percent(saved * t);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(big, 0, fm.getAscent() - 6);
        g2.setFont(Theme.font(15f, Font.PLAIN));
        g2.setColor(Theme.text());
        g2.drawString(saved >= 0 ? "smaller" : "bigger", fm.stringWidth(big) + 10, fm.getAscent() - 12);

        int y = fm.getAscent() + 14;
        int labelW = 58;
        int area = Math.max(40, getWidth() - labelW - 100);
        String[] labels = {"Before", "After"};
        long[] values = {before, after};
        for (int i = 0; i < 2; i++) {
            g2.setFont(Theme.font(13f, Font.PLAIN));
            g2.setColor(Theme.text());
            g2.drawString(labels[i], 0, y + 15);
            double shown = i == 0 ? before : before + (after - before) * t;   // the "after" bar shrinks into place
            double w = Math.max(3, shown / Math.max(1, before) * area);
            g2.setColor(i == 0 ? Theme.series() : Theme.accent());
            g2.fill(new RoundRectangle2D.Double(labelW, y + 2, w, 18, 8, 8));
            g2.setColor(Theme.text());
            g2.setFont(Theme.font(12.5f, Font.BOLD));
            g2.drawString(Format.number(values[i]) + " bits", (float) (labelW + w + 8), y + 16);
            y += 30;
        }
        g2.dispose();
    }
}
