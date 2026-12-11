package huffman.gui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.geom.RoundRectangle2D;

/** A panel with a rounded, slightly raised background. */
public class Card extends JPanel {

    private static Card hovered;
    private static boolean trackingInstalled;
    private float glow;                              // 0..1, animated
    private final Animator glowAnimator = new Animator();

    public Card(LayoutManager layout) {
        super(layout);
        installHoverTracking();
        setOpaque(false);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14));
    }

    /** One listener for the whole app: the card under the mouse gets a soft blue border. */
    private static void installHoverTracking() {
        if (trackingInstalled) {
            return;
        }
        trackingInstalled = true;
        java.awt.Toolkit.getDefaultToolkit().addAWTEventListener(e -> {
            if (!(e instanceof java.awt.event.MouseEvent me) || !(me.getSource() instanceof java.awt.Component c)) {
                return;
            }
            if (me.getID() != java.awt.event.MouseEvent.MOUSE_MOVED && me.getID() != java.awt.event.MouseEvent.MOUSE_ENTERED
                    && me.getID() != java.awt.event.MouseEvent.MOUSE_EXITED) {
                return;
            }
            Card card = c instanceof Card self ? self : (Card) javax.swing.SwingUtilities.getAncestorOfClass(Card.class, c);
            if (me.getID() == java.awt.event.MouseEvent.MOUSE_EXITED && card != null) {
                java.awt.Point p = javax.swing.SwingUtilities.convertPoint(c, me.getPoint(), card);
                if (!card.contains(p)) {
                    card = null;
                }
            }
            if (card != hovered) {
                if (hovered != null) {
                    hovered.fadeGlow(0);
                }
                hovered = card;
                if (card != null) {
                    card.fadeGlow(1);
                }
            }
        }, java.awt.AWTEvent.MOUSE_MOTION_EVENT_MASK | java.awt.AWTEvent.MOUSE_EVENT_MASK);
    }

    private void fadeGlow(float target) {
        float from = glow;
        glowAnimator.start(180, t -> {
            glow = (float) (from + (target - from) * t);
            repaint();
        }, null);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, 14, 14);
        g2.setColor(Theme.card());
        g2.fill(shape);
        g2.setColor(glow > 0 ? Theme.mix(Theme.border(), Theme.series(), 0.55f * glow) : Theme.border());
        g2.setStroke(new BasicStroke(1f));
        g2.draw(shape);
        g2.dispose();
        super.paintComponent(g);
    }
}
