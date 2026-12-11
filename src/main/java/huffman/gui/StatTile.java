package huffman.gui;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import java.awt.Font;

/** A small card showing one headline number with a caption, e.g. "Entropy 2.04 bits/symbol". */
public final class StatTile extends Card {

    private final JLabel value = new JLabel("–");
    private final JLabel caption = new JLabel();
    private final JLabel detail = new JLabel(" ");

    public StatTile(String title) {
        super(null);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        caption.setText(title);
        add(caption);
        add(value);
        add(detail);
        updateFonts();
    }

    private void updateFonts() {
        caption.setFont(Theme.font(12f, Font.PLAIN));
        Theme.secondary(caption);
        value.setFont(Theme.font(22f, Font.BOLD));
        detail.setFont(Theme.font(11.5f, Font.PLAIN));
        Theme.secondary(detail);
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (value != null) {
            updateFonts();
        }
    }

    public void set(String valueText, String detailText) {
        if (counter != null) {
            counter.stop();
        }
        shown = 0;
        value.setText(valueText);
        detail.setText(detailText == null || detailText.isEmpty() ? " " : detailText);
    }

    private final Animator counter = new Animator();
    private double shown;

    /** Shows a number that counts up (or down) from the old value to the new one. */
    public void setNumber(double target, java.util.function.DoubleFunction<String> format, String detailText) {
        double from = shown;
        shown = target;
        detail.setText(detailText == null || detailText.isEmpty() ? " " : detailText);
        counter.start(700, t -> value.setText(format.apply(from + (target - from) * Animator.easeOut(t))), null);
    }

    public void setTip(String tip) {
        setToolTipText(tip);
        value.setToolTipText(tip);
        caption.setToolTipText(tip);
        detail.setToolTipText(tip);
    }
}
