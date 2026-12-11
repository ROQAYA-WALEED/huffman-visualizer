package huffman.gui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Starts the Huffman Coding Visualizer. */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        if (args.length > 0) {                       // command-line mode, see huffman.cli.CommandLine
            System.exit(huffman.cli.CommandLine.run(args));
        }
        System.setProperty("flatlaf.uiScale.allowScaleDown", "true");
        SwingUtilities.invokeLater(() -> {
            applyTheme(true);
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
            frame.showWelcomeIfWanted();
        });
    }

    /** Switches between the dark and light FlatLaf themes and repaints every window. */
    public static void applyTheme(boolean dark) {
        FlatLaf.setup(dark ? new FlatDarkLaf() : new FlatLightLaf());
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("ProgressBar.arc", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("TabbedPane.showTabSeparators", false);
        UIManager.put("TabbedPane.tabHeight", 38);
        UIManager.put("TabbedPane.selectedBackground", null);
        UIManager.put("Table.rowHeight", 28);
        UIManager.put("Table.showHorizontalLines", true);
        FlatLaf.updateUI();
    }
}
