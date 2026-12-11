package huffman.gui;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The guided tour ("explain it to me" mode): the screen is dimmed, one part of the window is
 * highlighted, and a bubble explains it. Next / Back / Skip, or the arrow keys and Esc.
 */
public final class TourOverlay extends JComponent {

    /** One stop of the tour. */
    private record Step(int tab, String target, String title, String text) {
    }

    private static final List<Step> STEPS = List.of(
        new Step(-1, "tour.input", "Type anything", "Write or paste any text here. Every view updates while you type."),
        new Step(-1, "tour.examples", "Or pick an example", "Ready-made texts: very uneven ones, one letter only, Arabic, emoji…"),
        new Step(-1, "tour.summary", "The result in one line", "How many characters, how many different ones, and how many bits Huffman needs instead of the original."),
        new Step(0, "tour.chart", "Step 1: count", "Each bar is one character. Tall bars are frequent characters: they will get the shortest codes. Click a bar to follow it in every tab."),
        new Step(0, "tour.savings", "Before and after", "The size before and after Huffman coding, and how much you save."),
        new Step(1, "tour.tree", "Step 2: build the tree", "Press Play: the two smallest nodes glow, then join under a new parent. This repeats until one node, the root, is left."),
        new Step(1, "tour.sidebar", "The priority queue", "A min-heap always hands us the two smallest nodes. The text explains every step."),
        new Step(1, "tour.decode", "Watch decoding", "Bits walk down the tree: 0 = left, 1 = right. At a leaf, we found a letter and jump back to the root."),
        new Step(1, "tour.export", "Export", "Save the tree as a picture, or a PDF report for your presentation."),
        new Step(2, "tour.table", "Step 3: the codes", "Every character with its count and its Huffman code. Below, your text written in code."),
        new Step(3, "tour.compress", "Compress real files", "Compress and decompress any file. Every result is checked automatically."),
        new Step(4, "tour.steps", "Step by step", "Pick Huffman, RLE or LZW and press Play. Each step shows what happens, the code that runs (right) and its time complexity (bottom).")
    );

    private final JFrame frame;
    private final JTabbedPane tabs;
    private int index;
    private Rectangle2D shown;               // highlight rectangle, animated between steps
    private Rectangle2D from;
    private Rectangle2D to;
    private final Animator animator = new Animator();
    private final List<Rectangle> buttons = new ArrayList<>();   // back, next, skip
    private float fade = 1;

    public TourOverlay(JFrame frame, JTabbedPane tabs) {
        this.frame = frame;
        this.tabs = tabs;
        setOpaque(false);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (buttons.size() == 3) {
                    if (buttons.get(0).contains(e.getPoint())) {
                        go(index - 1);
                    } else if (buttons.get(1).contains(e.getPoint())) {
                        go(index + 1);
                    } else if (buttons.get(2).contains(e.getPoint())) {
                        close();
                    }
                }
            }
        };
        addMouseListener(mouse);              // the overlay catches all clicks while visible
        addMouseMotionListener(new MouseAdapter() {
        });
        bind("RIGHT", () -> go(index + 1));
        bind("ENTER", () -> go(index + 1));
        bind("LEFT", () -> go(index - 1));
        bind("ESCAPE", this::close);
    }

    private void bind(String key, Runnable action) {
        registerKeyboardAction(e -> action.run(), KeyStroke.getKeyStroke(key), WHEN_IN_FOCUSED_WINDOW);
    }

    public void start() {
        frame.setGlassPane(this);
        setVisible(true);
        requestFocusInWindow();
        shown = null;
        animator.start(250, t -> {
            fade = (float) t;
            repaint();
        }, null);
        go(0);
    }

    private void close() {
        animator.stop();
        setVisible(false);
    }

    private void go(int i) {
        if (i < 0) {
            return;
        }
        if (i >= STEPS.size()) {
            close();
            return;
        }
        index = i;
        Step step = STEPS.get(i);
        if (step.tab() >= 0) {
            tabs.setSelectedIndex(step.tab());
        }
        // Wait for the tab to lay out, then glide the highlight to the new target.
        SwingUtilities.invokeLater(() -> {
            Rectangle2D target = targetBounds(step);
            from = shown == null ? target : shown;
            to = target;
            animator.start(320, t -> {
                double e = Animator.easeInOut(t);
                shown = new Rectangle2D.Double(
                        from.getX() + (to.getX() - from.getX()) * e,
                        from.getY() + (to.getY() - from.getY()) * e,
                        from.getWidth() + (to.getWidth() - from.getWidth()) * e,
                        from.getHeight() + (to.getHeight() - from.getHeight()) * e);
                if (fade < 1) {
                    fade = (float) Math.max(fade, t);
                }
                repaint();
            }, null);
        });
    }

    private Rectangle2D targetBounds(Step step) {
        Component c = find(frame.getContentPane(), step.target());
        if (c == null || !c.isShowing()) {
            return new Rectangle2D.Double(getWidth() / 2.0 - 100, getHeight() / 2.0 - 40, 200, 80);
        }
        Rectangle r = SwingUtilities.convertRectangle(c.getParent(), c.getBounds(), this);
        return new Rectangle2D.Double(r.x - 6, r.y - 6, r.width + 12, r.height + 12);
    }

    private static Component find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) {
                return c;
            }
            if (c instanceof Container inner) {
                Component found = find(inner, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (shown == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        g2.setComposite(AlphaComposite.SrcOver.derive(fade));

        // Dim everything except the highlighted part.
        RoundRectangle2D hole = new RoundRectangle2D.Double(shown.getX(), shown.getY(), shown.getWidth(), shown.getHeight(), 16, 16);
        Area dim = new Area(new Rectangle(0, 0, getWidth(), getHeight()));
        dim.subtract(new Area(hole));
        g2.setColor(new Color(0, 0, 0, 150));
        g2.fill(dim);
        g2.setColor(Theme.accent());
        g2.setStroke(new BasicStroke(3f));
        g2.draw(hole);

        // The bubble.
        Step step = STEPS.get(index);
        int bw = 380;
        g2.setFont(Theme.font(14f, Font.PLAIN));
        FontMetrics fm = g2.getFontMetrics();
        List<String> lines = wrap(step.text(), fm, bw - 36);
        int bh = 34 + 26 + lines.size() * fm.getHeight() + 56;
        double bx = Math.max(12, Math.min(getWidth() - bw - 12, shown.getCenterX() - bw / 2.0));
        boolean below = shown.getMaxY() + bh + 20 < getHeight();
        double by = below ? shown.getMaxY() + 14 : Math.max(12, shown.getY() - bh - 14);
        if (!below && shown.getY() - bh - 14 < 12) {             // no room above or below: put it inside
            by = Math.min(getHeight() - bh - 12, shown.getY() + 20);
        }
        Color bubble = Theme.card();
        g2.setColor(new Color(0, 0, 0, 60));
        g2.fill(new RoundRectangle2D.Double(bx + 2, by + 4, bw, bh, 18, 18));
        g2.setColor(bubble);
        g2.fill(new RoundRectangle2D.Double(bx, by, bw, bh, 18, 18));
        // Little arrow pointing at the highlight.
        int ax = (int) Math.max(bx + 24, Math.min(bx + bw - 24, shown.getCenterX()));
        int[] xs = {ax - 10, ax + 10, ax};
        int[] ys = below ? new int[] {(int) by + 1, (int) by + 1, (int) by - 10}
                : new int[] {(int) (by + bh - 1), (int) (by + bh - 1), (int) (by + bh + 10)};
        g2.fillPolygon(xs, ys, 3);

        int x = (int) bx + 18;
        int y = (int) by + 30;
        g2.setFont(Theme.font(12f, Font.BOLD));
        g2.setColor(Theme.accent());
        g2.drawString((index + 1) + " / " + STEPS.size(), x, y - 8);
        g2.setFont(Theme.font(17f, Font.BOLD));
        g2.setColor(Theme.text());
        g2.drawString(step.title(), x, y + 16);
        y += 26;
        g2.setFont(Theme.font(14f, Font.PLAIN));
        for (String line : lines) {
            y += fm.getHeight();
            g2.drawString(line, x, y);
        }

        // Buttons: Back, Next, Skip.
        buttons.clear();
        int buttonY = (int) (by + bh - 44);
        String nextText = index == STEPS.size() - 1 ? "Finish" : "Next →";
        buttons.add(button(g2, "← Back", x, buttonY, index > 0, false));
        buttons.add(button(g2, nextText, (int) bx + bw - 18 - 96, buttonY, true, true));
        buttons.add(button(g2, "Skip tour", x + 96, buttonY, true, false));
        g2.dispose();
    }

    private Rectangle button(Graphics2D g2, String text, int x, int y, boolean enabled, boolean primary) {
        Rectangle r = new Rectangle(x, y, 88, 30);
        g2.setColor(primary ? Theme.series() : Theme.withAlpha(Theme.textSecondary(), enabled ? 0.18f : 0.07f));
        g2.fill(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 10, 10));
        g2.setFont(Theme.font(13f, Font.BOLD));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(primary ? Theme.onFill() : enabled ? Theme.text() : Theme.textSecondary());
        g2.drawString(text, r.x + (r.width - fm.stringWidth(text)) / 2, r.y + 20);
        return enabled ? r : new Rectangle();
    }

    private static List<String> wrap(String text, FontMetrics fm, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(candidate) > width && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }
}
