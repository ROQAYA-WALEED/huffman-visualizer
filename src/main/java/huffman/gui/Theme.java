package huffman.gui;

import com.formdev.flatlaf.FlatLaf;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Colors and fonts used by the custom-drawn views. The values change with the light / dark theme.
 * Data marks use one blue; orange is only used to highlight what you are looking at.
 */
public final class Theme {

    private Theme() {
    }

    private static boolean forceLight;

    /** While true, all colors are the light-theme ones (used to export images and PDF reports). */
    public static void setForceLight(boolean value) {
        forceLight = value;
    }

    public static boolean dark() {
        return !forceLight && FlatLaf.isLafDark();
    }

    /** Main data color (bars, leaves). */
    public static Color series() {
        return dark() ? new Color(0x338CED) : new Color(0x257DE0);
    }

    /** Highlight color (selected symbol, the two nodes being merged). */
    public static Color accent() {
        return dark() ? new Color(0xE76624) : new Color(0xF47230);
    }

    /** Color of a freshly created parent node. */
    public static Color fresh() {
        return dark() ? new Color(0x00A888) : new Color(0x00B894);
    }

    /** Good / success color (always paired with a ✓ and words). */
    public static Color good() {
        return dark() ? new Color(0x0AAC23) : new Color(0x006C10);
    }

    public static Color bad() {
        return dark() ? new Color(0xEB6263) : new Color(0xC62828);
    }

    /** Internal (non-leaf) tree nodes. */
    public static Color internalNode() {
        return dark() ? new Color(0x4A4F57) : new Color(0xDDE1E6);
    }

    public static Color surface() {
        return forceLight ? Color.WHITE : UIManager.getColor("Panel.background");
    }

    /** A slightly raised surface for cards. */
    public static Color card() {
        return dark() ? new Color(0x2B2D30) : new Color(0xFFFFFF);
    }

    public static Color border() {
        return dark() ? new Color(0x3D4045) : new Color(0xDCDFE4);
    }

    public static Color text() {
        return forceLight ? new Color(0x191919) : UIManager.getColor("Label.foreground");
    }

    public static Color textSecondary() {
        return dark() ? new Color(0x9C9C9C) : new Color(0x666666);
    }

    public static Color grid() {
        return dark() ? new Color(255, 255, 255, 22) : new Color(0, 0, 0, 18);
    }

    /** Text drawn on top of a blue / orange fill. */
    public static Color onFill() {
        return Color.WHITE;
    }

    /** Grey "secondary" text that follows the light / dark theme. */
    public static void secondary(javax.swing.JComponent c) {
        c.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");
    }

    public static Font font(float size, int style) {
        Font base = UIManager.getFont("Label.font");
        return base.deriveFont(style, size);
    }

    private static String monoFamily;

    /** A monospaced font for bits; picks the nicest one installed. */
    public static Font mono(float size) {
        if (monoFamily == null) {
            java.util.Set<String> installed = new java.util.HashSet<>(java.util.Arrays.asList(
                    java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            monoFamily = Font.MONOSPACED;
            for (String f : new String[] {"JetBrains Mono", "Cascadia Mono", "Consolas", "Menlo", "SF Mono",
                "DejaVu Sans Mono", "Liberation Mono", "Courier New"}) {
                if (installed.contains(f)) {
                    monoFamily = f;
                    break;
                }
            }
        }
        return new Font(monoFamily, Font.PLAIN, Math.round(size));
    }

    public static Color withAlpha(Color c, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255)));
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    public static Color mix(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    public static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }
}
