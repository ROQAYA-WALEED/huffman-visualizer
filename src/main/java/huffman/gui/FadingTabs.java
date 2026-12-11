package huffman.gui;

import javax.swing.JTabbedPane;
import java.awt.AlphaComposite;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/** A tabbed pane that cross-fades from the old tab to the new one. */
public final class FadingTabs extends JTabbedPane {

    private final Animator animator = new Animator();
    private BufferedImage oldTab;
    private Rectangle oldBounds;
    private float alpha;

    @Override
    public void setSelectedIndex(int index) {
        Component old = getSelectedComponent();
        if (old != null && isShowing() && index != getSelectedIndex() && old.getWidth() > 0 && old.getHeight() > 0) {
            oldBounds = old.getBounds();
            oldTab = new BufferedImage(old.getWidth(), old.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = oldTab.createGraphics();
            old.paint(g);
            g.dispose();
            super.setSelectedIndex(index);
            animator.start(260, t -> {
                alpha = (float) (1 - Animator.easeOut(t));
                repaint();
            }, () -> {
                oldTab = null;
                repaint();
            });
        } else {
            super.setSelectedIndex(index);
        }
    }

    @Override
    public void paint(Graphics g) {
        super.paint(g);
        if (oldTab != null && alpha > 0) {
            Graphics2D g2 = (Graphics2D) g.create();
            // The old tab fades out and drifts up a little; the new one shows through.
            g2.setComposite(AlphaComposite.SrcOver.derive(alpha));
            g2.drawImage(oldTab, oldBounds.x, oldBounds.y - Math.round((1 - alpha) * 12), null);
            g2.dispose();
        }
    }
}
