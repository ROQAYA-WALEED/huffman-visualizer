package huffman.gui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.geom.Ellipse2D;
import java.util.prefs.Preferences;

/** The welcome screen: the idea of Huffman coding in a few lines, and a quick way to start. */
public final class WelcomeDialog extends JDialog {

    private static final Preferences PREFS = Preferences.userNodeForPackage(WelcomeDialog.class);
    private static final String SHOW_KEY = "showWelcome";

    public static boolean shouldShowAtStartup() {
        return PREFS.getBoolean(SHOW_KEY, true);
    }

    /**
     * @param onExample  load a sample text and show it
     * @param onTour     start the guided tour
     */
    public WelcomeDialog(JFrame owner, Runnable onExample, Runnable onTour) {
        super(owner, "Welcome", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBorder(BorderFactory.createEmptyBorder(26, 30, 22, 30));

        JPanel top = new JPanel(new BorderLayout(18, 0));
        top.setOpaque(false);
        top.add(new TreeLogo(), BorderLayout.WEST);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        JLabel title = new JLabel("Welcome to the Huffman Coding Visualizer");
        title.setFont(Theme.font(22f, Font.BOLD));
        JLabel subtitle = new JLabel("Learn how files are compressed, one step at a time.");
        Theme.secondary(subtitle);
        subtitle.setFont(Theme.font(14f, Font.PLAIN));
        titles.add(title);
        titles.add(subtitle);
        top.add(titles, BorderLayout.CENTER);
        root.add(top, BorderLayout.NORTH);

        JPanel steps = new JPanel();
        steps.setOpaque(false);
        steps.setLayout(new BoxLayout(steps, BoxLayout.Y_AXIS));
        JLabel idea = new JLabel("<html><div style='width:520px'>Normally every character takes the same space "
                + "(8 bits). <b>Huffman's idea:</b> give <b>short codes to frequent characters</b> and long codes to "
                + "rare ones. In <i>abracadabra</i>, “a” appears 5 times, so it gets just 1 bit.</div></html>");
        idea.setFont(Theme.font(14.5f, Font.PLAIN));
        steps.add(idea);
        steps.add(Box.createVerticalStrut(14));
        String[][] items = {
            {"1", "Count", "how often each character appears."},
            {"2", "Build a tree", "by joining the two least frequent nodes, again and again (using a min-heap)."},
            {"3", "Read the codes", "from the tree: left = 0, right = 1."},
            {"4", "Replace", "every character by its code. Decoding walks the tree bit by bit."},
        };
        for (String[] item : items) {
            JLabel row = new JLabel("<html><div style='width:480px'><b>" + item[1] + "</b> " + item[2] + "</div></html>");
            row.setIcon(new StepIcon(item[0]));
            row.setIconTextGap(12);
            row.setFont(Theme.font(14f, Font.PLAIN));
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            steps.add(row);
            steps.add(Box.createVerticalStrut(8));
        }
        root.add(steps, BorderLayout.CENTER);

        JCheckBox showAgain = new JCheckBox("Show this at startup", shouldShowAtStartup());
        showAgain.addActionListener(e -> PREFS.putBoolean(SHOW_KEY, showAgain.isSelected()));
        JButton example = new JButton("Try an example ▶");
        example.putClientProperty("JButton.buttonType", "default");
        JButton tour = new JButton("Take the tour");
        JButton start = new JButton("Start");
        example.addActionListener(e -> {
            dispose();
            onExample.run();
        });
        tour.addActionListener(e -> {
            dispose();
            onTour.run();
        });
        start.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(start);
        buttons.add(tour);
        buttons.add(example);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(showAgain, BorderLayout.WEST);
        bottom.add(buttons, BorderLayout.EAST);
        root.add(bottom, BorderLayout.SOUTH);

        root.registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setContentPane(root);
        getRootPane().setDefaultButton(example);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    /** A blue circle with a step number. */
    private static final class StepIcon implements javax.swing.Icon {
        private final String text;

        StepIcon(String text) {
            this.text = text;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(Theme.series());
            g2.fill(new Ellipse2D.Double(x, y, 26, 26));
            g2.setColor(Theme.onFill());
            g2.setFont(Theme.font(13f, Font.BOLD));
            var fm = g2.getFontMetrics();
            g2.drawString(text, x + 13 - fm.stringWidth(text) / 2, y + 13 + (fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 26;
        }

        @Override
        public int getIconHeight() {
            return 26;
        }
    }

    /** A small tree drawing. */
    private static final class TreeLogo extends JComponent {
        TreeLogo() {
            setPreferredSize(new Dimension(64, 56));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setStroke(new java.awt.BasicStroke(3f));
            g2.setColor(Theme.accent());
            g2.drawLine(32, 12, 14, 44);
            g2.drawLine(32, 12, 50, 44);
            g2.setColor(Theme.internalNode());
            g2.fill(new Ellipse2D.Double(21, 1, 22, 22));
            g2.setColor(Theme.series());
            g2.fill(new Ellipse2D.Double(3, 33, 22, 22));
            g2.fill(new Ellipse2D.Double(39, 33, 22, 22));
            g2.dispose();
        }
    }
}
