package huffman.gui;

import huffman.core.HuffmanNode;
import huffman.core.HuffmanTree;
import huffman.core.Symbols;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.util.List;

/** Tab 2: watch the Huffman tree being built, step by step. */
public final class TreePanel extends JPanel {

    private final AppState state;
    private final TreeCanvas canvas;
    private final JLabel stepTitle = new JLabel();
    private final JEditorPane explanation = new JEditorPane("text/html", "");
    private final DefaultListModel<HuffmanNode> queueModel = new DefaultListModel<>();
    private final JList<HuffmanNode> queueList = new JList<>(queueModel);
    private final JButton playButton = new JButton("▶  Play");
    private final JButton backButton = new JButton("◀  Back");
    private final JButton nextButton = new JButton("Next  ▶");
    private final JButton resetButton = new JButton("⏮");
    private final JButton finishButton = new JButton("⏭");
    private final JLabel zoomLabel = new JLabel("100%");
    private final JButton decodeButton = new JButton("Decode ▶");
    private final JButton exportButton = new JButton("Export ▾");
    private final JLabel legend = new JLabel();

    public TreePanel(AppState state) {
        super(new BorderLayout(12, 12));
        this.state = state;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));
        canvas = new TreeCanvas(state);

        // Tree area.
        Card treeCard = new Card(new BorderLayout(0, 8));
        JScrollPane scroll = new PlainScroll(canvas);
        treeCard.add(scroll, BorderLayout.CENTER);
        treeCard.setName("tour.tree");
        treeCard.add(buildControls(), BorderLayout.SOUTH);
        add(treeCard, BorderLayout.CENTER);

        add(buildSidebar(), BorderLayout.EAST);

        canvas.onChange(this::refresh);
        bindKeys();
        refresh();
    }

    private JComponent buildControls() {
        JPanel controls = new JPanel(new BorderLayout());
        controls.setOpaque(false);

        JPanel playback = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        playback.setOpaque(false);
        resetButton.setToolTipText("Back to the start (Home)");
        finishButton.setToolTipText("Jump to the finished tree (End)");
        backButton.setToolTipText("Previous step (←)");
        nextButton.setToolTipText("Next step (→)");
        playButton.setToolTipText("Play / pause (Space)");
        playButton.putClientProperty("JButton.buttonType", "default");
        playButton.setPreferredSize(new Dimension(110, playButton.getPreferredSize().height));
        resetButton.addActionListener(e -> canvas.reset());
        backButton.addActionListener(e -> canvas.back());
        playButton.addActionListener(e -> togglePlay());
        nextButton.addActionListener(e -> canvas.next());
        finishButton.addActionListener(e -> canvas.finish());
        playback.add(resetButton);
        playback.add(backButton);
        playback.add(playButton);
        playback.add(nextButton);
        playback.add(finishButton);

        JLabel speedLabel = new JLabel("  Speed");
        Theme.secondary(speedLabel);
        JSlider speed = new JSlider(0, 8, 4);
        speed.setPreferredSize(new Dimension(96, speed.getPreferredSize().height));
        speed.setToolTipText("Animation speed");
        speed.addChangeListener(e -> canvas.setSpeed(Math.pow(2, (speed.getValue() - 4) / 2.0)));
        playback.add(speedLabel);
        playback.add(speed);
        decodeButton.setName("tour.decode");
        playButton.setName("tour.play");
        exportButton.setName("tour.export");
        decodeButton.setToolTipText("Watch the bits of your text walk down the tree to find each letter");
        decodeButton.addActionListener(e -> toggleDecode());
        playback.add(Box.createHorizontalStrut(6));
        playback.add(decodeButton);
        controls.add(playback, BorderLayout.WEST);

        JPanel zoom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        zoom.setOpaque(false);
        JButton out = new JButton("−");
        JButton in = new JButton("+");
        JButton fit = new JButton("Fit");
        out.setToolTipText("Zoom out (Ctrl + mouse wheel)");
        in.setToolTipText("Zoom in (Ctrl + mouse wheel)");
        fit.setToolTipText("Fit the whole tree in view");
        out.addActionListener(e -> canvas.setZoom(canvas.getZoom() / 1.2));
        in.addActionListener(e -> canvas.setZoom(canvas.getZoom() * 1.2));
        fit.addActionListener(e -> canvas.zoomToFit());
        Theme.secondary(zoomLabel);
        exportButton.setToolTipText("Save the tree as an image, or a PDF report");
        exportButton.addActionListener(e -> {
            javax.swing.JPopupMenu menu = new javax.swing.JPopupMenu();
            javax.swing.JMenuItem png = new javax.swing.JMenuItem("Save tree as PNG image…");
            png.addActionListener(x -> Exporter.saveTreeImage(this, state.getAnalysis()));
            javax.swing.JMenuItem pdf = new javax.swing.JMenuItem("Save PDF report…");
            pdf.addActionListener(x -> Exporter.savePdfReport(this, state.getAnalysis()));
            menu.add(png);
            menu.add(pdf);
            menu.show(exportButton, 0, exportButton.getHeight());
        });
        zoom.add(exportButton);
        zoom.add(zoomLabel);
        zoom.add(out);
        zoom.add(fit);
        zoom.add(in);
        controls.add(zoom, BorderLayout.EAST);
        return controls;
    }

    private JComponent buildSidebar() {
        Card side = new Card(new BorderLayout(0, 10));
        side.setName("tour.sidebar");
        side.setPreferredSize(new Dimension(290, 100));

        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.setOpaque(false);
        stepTitle.setFont(Theme.font(16f, Font.BOLD));
        explanation.setEditable(false);
        explanation.setOpaque(false);
        explanation.setFocusable(false);
        explanation.setBorder(null);
        explanation.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        top.add(stepTitle, BorderLayout.NORTH);
        top.add(explanation, BorderLayout.CENTER);
        side.add(top, BorderLayout.NORTH);

        JPanel queuePanel = new JPanel(new BorderLayout(0, 6));
        queuePanel.setOpaque(false);
        JLabel queueTitle = new JLabel("<html><b>Priority queue</b> (smallest first)</html>");
        queueTitle.setToolTipText("A min-heap: taking out the smallest node costs O(log n)");
        queuePanel.add(queueTitle, BorderLayout.NORTH);
        queueList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        queueList.setFocusable(false);
        queueList.setCellRenderer(new QueueRenderer());
        JScrollPane listScroll = new JScrollPane(queueList);
        queuePanel.add(listScroll, BorderLayout.CENTER);
        side.add(queuePanel, BorderLayout.CENTER);

        legend.setText(legendText());
        Theme.secondary(legend);
        side.add(legend, BorderLayout.SOUTH);
        return side;
    }

    /** The legend uses the theme colors, so it is rebuilt when the theme changes. */
    private static String legendText() {
        return "<html><span style='color:" + hex(Theme.series()) + "'>●</span> leaf (a symbol) &nbsp;"
                + "<span style='color:" + hex(Theme.internalNode()) + "'>●</span> joined node<br>"
                + "<span style='color:" + hex(Theme.accent()) + "'>●</span> two smallest, being joined<br>"
                + "<span style='color:" + hex(Theme.fresh()) + "'>●</span> new parent = their sum<br>"
                + "Left edge = <b>0</b>, right edge = <b>1</b></html>";
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (legend != null) {
            legend.setText(legendText());
        }
    }

    private static String hex(java.awt.Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    private void bindKeys() {
        bind("SPACE", "play", this::togglePlay);
        bind("RIGHT", "next", canvas::next);
        bind("LEFT", "back", canvas::back);
        bind("HOME", "reset", canvas::reset);
        bind("END", "finish", canvas::finish);
    }

    private void bind(String key, String name, Runnable action) {
        canvas.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key), name);
        canvas.getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    /** The bits to decode: the start of the typed text (or a few frequent bytes of a file). */
    private String bitsToDecode() {
        Analysis a = state.getAnalysis();
        HuffmanTree tree = a.tree();
        StringBuilder bits = new StringBuilder();
        if (a.text() != null) {
            int[] cps = a.text().codePoints().toArray();
            for (int i = 0; i < cps.length && bits.length() < 40; i++) {
                bits.append(tree.getCode(cps[i]));
            }
        } else {
            for (HuffmanNode leaf : tree.getLeaves()) {
                if (bits.length() >= 40) {
                    break;
                }
                bits.append(tree.getCode(leaf.getSymbol()));
            }
        }
        return bits.toString();
    }

    private void toggleDecode() {
        if (canvas.isDecoding()) {
            canvas.stopDecode();
        } else {
            canvas.startDecode(bitsToDecode());
        }
        canvas.requestFocusInWindow();
    }

    private void togglePlay() {
        if (canvas.isPlaying()) {
            canvas.pause();
        } else {
            canvas.play();
        }
        canvas.requestFocusInWindow();
    }

    /** Updates the buttons, the step text and the queue list. */
    private void refresh() {
        HuffmanTree tree = canvas.getTree();
        int steps = canvas.getStepCount();
        int step = canvas.getStep();
        boolean empty = tree == null || tree.isEmpty();
        boolean bytes = !empty && tree.getFrequencies().isBytes();

        playButton.setText(canvas.isPlaying() ? "⏸  Pause" : "▶  Play");
        playButton.setEnabled(!empty && steps > 0);
        backButton.setEnabled(step > 0 || canvas.isAnimating());
        resetButton.setEnabled(step > 0 || canvas.isAnimating());
        nextButton.setEnabled(step < steps);
        finishButton.setEnabled(step < steps);
        zoomLabel.setText(Math.round(canvas.getZoom() * 100) + "%");
        decodeButton.setEnabled(!empty);
        decodeButton.setText(canvas.isDecoding() ? "■ Stop decoding" : "Decode ▶");
        exportButton.setEnabled(!empty);

        queueModel.clear();
        if (empty) {
            stepTitle.setText("No tree yet");
            explanation.setText(html("Type some text at the top. Each different character becomes a leaf."));
            return;
        }
        List<HuffmanNode> queue = canvas.currentQueue();
        queue.forEach(queueModel::addElement);

        HuffmanTree.BuildStep next = canvas.nextStep();
        if (canvas.isDecoding()) {
            String bits = canvas.getDecodeBits();
            int read = canvas.getDecodeIndex();
            boolean done = read >= bits.length();
            stepTitle.setText(done ? "Decoded! ✓" : "Decoding…");
            String shown = "<span style='color:" + hex(Theme.textSecondary()) + "'>" + bits.substring(0, read) + "</span>"
                    + (done ? "" : "<b style='color:" + hex(Theme.accent()) + "'>" + bits.charAt(read) + "</b>"
                    + bits.substring(read + 1));
            explanation.setText(html("Start at the <b>root</b>. Read one bit: <b>0</b> = go left, <b>1</b> = go right. "
                    + "When you reach a <b>leaf</b>, write its letter and jump back to the root."
                    + "<br><br><code style='font-size:13px'>" + shown + "</code>"
                    + "<br><br>Decoded so far: <b style='font-size:15px'>"
                    + FrequencyChart.escape(canvas.getDecoded().replace("\n", "⏎")) + "</b>"));
            return;
        }
        if (steps == 0) {
            stepTitle.setText("Only one symbol");
            explanation.setText(html("With a single different symbol the tree is just one leaf. "
                    + "We give it the code <b>0</b>, so each symbol costs 1 bit."));
        } else if (step == 0 && !canvas.isAnimating()) {
            stepTitle.setText("Start: " + queue.size() + " leaves");
            explanation.setText(html("Every symbol is a leaf with its frequency. All leaves go into a "
                    + "<b>min-priority queue</b>, so the smallest is always at the front. "
                    + "Press <b>▶ Play</b> or <b>Next</b> to start joining them."));
        } else if (next != null) {
            HuffmanNode a = next.getLeft();
            HuffmanNode b = next.getRight();
            stepTitle.setText("Step " + (step + 1) + " of " + steps);
            explanation.setText(html("Take the <b>two smallest</b> from the queue: "
                    + name(a, bytes) + " and " + name(b, bytes) + ". Join them under a new node with frequency "
                    + "<b>" + Format.number(a.getFrequency()) + " + " + Format.number(b.getFrequency()) + " = "
                    + Format.number(next.getParent().getFrequency()) + "</b>, and put it back in the queue."
                    + "<br><br>The smaller one goes left (<b>0</b>), the other right (<b>1</b>)."));
        } else {
            stepTitle.setText("Done! ✓");
            Integer sel = state.getSelected();
            String selected = sel == null ? "" : "<br><br>" + FrequencyChart.escape(Symbols.label(sel, bytes))
                    + " → follow the orange path: <b><code>" + tree.getCode(sel) + "</code></b>";
            explanation.setText(html("One node is left: the <b>root</b> (" + Format.number(tree.getRoot().getFrequency())
                    + " = all symbols). <b>Click a leaf</b> to see its code: read the 0s and 1s on the way "
                    + "down from the root. Frequent symbols sit high up, so their codes are short." + selected));
        }
    }

    private String name(HuffmanNode node, boolean bytes) {
        if (node.isLeaf()) {
            return "<b>" + FrequencyChart.escape(Symbols.label(node.getSymbol(), bytes)) + "</b> ("
                    + Format.number(node.getFrequency()) + ")";
        }
        return "node {" + FrequencyChart.escape(canvas.contentsOf(node)) + "} (" + Format.number(node.getFrequency()) + ")";
    }

    private static String html(String body) {
        return "<html><body>" + body + "</body></html>";
    }

    /** Shows each queue entry; the two at the front are highlighted. */
    private final class QueueRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, false, false);
            HuffmanNode node = (HuffmanNode) value;
            boolean bytes = canvas.getTree().getFrequencies().isBytes();
            String what = node.isLeaf()
                    ? "<b>" + FrequencyChart.escape(Symbols.label(node.getSymbol(), bytes)) + "</b>"
                    : "{" + FrequencyChart.escape(canvas.contentsOf(node)) + "}";
            boolean front = index < 2 && canvas.nextStep() != null;
            String color = front ? hex(Theme.accent()) : hex(Theme.text());
            setText("<html><span style='color:" + color + "'>" + (front ? "▶ " : "&nbsp;&nbsp;&nbsp;") + what
                    + " &nbsp;<b>" + Format.number(node.getFrequency()) + "</b></span></html>");
            setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
            return this;
        }
    }
}
