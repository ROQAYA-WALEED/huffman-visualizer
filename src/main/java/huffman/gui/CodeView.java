package huffman.gui;

import javax.swing.JComponent;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.RoundRectangle2D;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Shows source code with line numbers; the lines running now are highlighted. */
public final class CodeView extends JComponent implements Scrollable {

    private static final Set<String> KEYWORDS = Set.of("for", "while", "if", "else", "return", "new", "int",
            "void", "var", "String", "char", "boolean");
    private static final Pattern WORDS = Pattern.compile("[A-Za-z_]+");
    private static final int LINE_H = 22;
    private static final int GUTTER = 40;

    private String[] code = new String[0];
    private int[] active = new int[0];
    private final Animator slide = new Animator();
    private double barY = -1;

    public void setCode(String[] code) {
        this.code = code;
        this.active = new int[0];
        barY = -1;
        revalidate();
        repaint();
    }

    public void setActive(int[] lines) {
        active = lines;
        if (lines.length > 0) {
            double target = lines[0] * LINE_H + 8;
            double from = barY < 0 ? target : barY;
            slide.start(220, t -> {
                barY = from + (target - from) * Animator.easeOut(t);
                repaint();
            }, null);
            int last = lines[lines.length - 1];
            scrollRectToVisible(new Rectangle(0, lines[0] * LINE_H - 30, 10, (last - lines[0] + 1) * LINE_H + 60));
        }
        repaint();
    }

    private boolean isActive(int line) {
        for (int a : active) {
            if (a == line) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        Font font = Theme.mono(13);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        if (active.length > 0 && barY >= 0) {
            double h = (active[active.length - 1] - active[0] + 1) * LINE_H;
            g2.setColor(Theme.withAlpha(Theme.accent(), 0.18f));
            g2.fill(new RoundRectangle2D.Double(4, barY, getWidth() - 8, h, 8, 8));
            g2.setColor(Theme.accent());
            g2.fill(new RoundRectangle2D.Double(4, barY, 4, h, 4, 4));
        }
        Color keyword = Theme.dark() ? new Color(0xCC7832) : new Color(0x0033B3);
        Color comment = Theme.dark() ? new Color(0x7A8A72) : new Color(0x8C8C8C);
        Color string = Theme.dark() ? new Color(0x6AAB73) : new Color(0x067D17);
        for (int i = 0; i < code.length; i++) {
            int y = 8 + i * LINE_H + (LINE_H + fm.getAscent() - fm.getDescent()) / 2;
            boolean on = isActive(i);
            g2.setColor(on ? Theme.accent() : Theme.textSecondary());
            String num = String.valueOf(i + 1);
            g2.drawString(num, GUTTER - 10 - fm.stringWidth(num), y);
            String line = code[i];
            int commentAt = line.indexOf("//");
            String body = commentAt >= 0 ? line.substring(0, commentAt) : line;
            int x = GUTTER;
            Matcher m = WORDS.matcher(body);
            int pos = 0;
            while (m.find()) {
                x = drawPart(g2, body.substring(pos, m.start()), x, y, plainColor(body, pos, on, string));
                String w = m.group();
                g2.setFont(KEYWORDS.contains(w) ? font.deriveFont(Font.BOLD) : font);
                x = drawPart(g2, w, x, y, KEYWORDS.contains(w) ? keyword : on ? Theme.text() : Theme.text());
                g2.setFont(font);
                pos = m.end();
            }
            x = drawPart(g2, body.substring(pos), x, y, Theme.text());
            if (commentAt >= 0) {
                drawPart(g2, line.substring(commentAt), x, y, comment);
            }
        }
        g2.dispose();
    }

    private static Color plainColor(String body, int pos, boolean on, Color string) {
        return Theme.text();
    }

    private static int drawPart(Graphics2D g2, String s, int x, int y, Color c) {
        g2.setColor(c);
        g2.drawString(s, x, y);
        return x + g2.getFontMetrics().stringWidth(s);
    }

    @Override
    public Dimension getPreferredSize() {
        int w = GUTTER + 20;
        FontMetrics fm = getFontMetrics(Theme.mono(13));
        for (String line : code) {
            w = Math.max(w, GUTTER + fm.stringWidth(line) + 20);
        }
        return new Dimension(w, code.length * LINE_H + 16);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return new Dimension(460, 500);
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        return LINE_H;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? visible.height - LINE_H : visible.width;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return getParent() != null && getParent().getWidth() > getPreferredSize().width;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return getParent() != null && getParent().getHeight() > getPreferredSize().height;
    }
}
