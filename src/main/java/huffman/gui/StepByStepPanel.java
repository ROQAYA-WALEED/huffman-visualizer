package huffman.gui;

import huffman.trace.AlgorithmInfo;
import huffman.trace.HuffmanTracer;
import huffman.trace.LzwTracer;
import huffman.trace.RleTracer;
import huffman.trace.TraceStep;
import huffman.trace.Tracer;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSplitPane;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Map;

/**
 * "Step by Step": runs one algorithm on the first characters of the text and lets you
 * walk through it like a debugger. The picture is in the middle, what happens in this
 * step is under it, the explanation and time complexity are at the bottom, and the
 * code that runs is highlighted on the right.
 */
public final class StepByStepPanel extends JPanel {

    private final AppState state;
    private final Tracer[] tracers = {new HuffmanTracer(), new RleTracer(), new LzwTracer()};
    private final String[] names = {"Huffman", "RLE", "LZW"};
    private final JToggleButton[] algoButtons = new JToggleButton[3];
    private Tracer tracer = tracers[0];

    private List<TraceStep> steps = List.of();
    private int[] input = new int[0];
    private int index;

    private final TraceView view = new TraceView();
    private final CodeView code = new CodeView();
    private final BigOChart chart = new BigOChart();
    private final JLabel caption = new JLabel();
    private final JLabel cost = new JLabel();
    private final JEditorPane stepText = html();
    private final JEditorPane infoText = html();
    private final JEditorPane variables = html();
    private final JLabel codeTitle = new JLabel();
    private final JLabel compare = new JLabel();
    private final JLabel counter = new JLabel();
    private final JSlider slider = new JSlider(0, 0, 0);
    private final JSlider speed = new JSlider(1, 10, 5);
    private final JButton play = new JButton("▶  Play");
    private final Timer timer = new Timer(700, e -> tick());
    private boolean updatingSlider;

    public StepByStepPanel(AppState state) {
        super(new BorderLayout(0, 10));
        this.state = state;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        setName("tour.steps");

        add(buildTop(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        installKeys();

        state.onAnalysis(a -> reload());
        reload();
    }

    // ---------- layout ----------

    private JComponent buildTop() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        bar.setOpaque(false);
        JLabel algo = new JLabel("Algorithm:");
        algo.setFont(algo.getFont().deriveFont(java.awt.Font.BOLD));
        bar.add(algo);
        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < tracers.length; i++) {
            int k = i;
            JToggleButton b = new JToggleButton(names[i]);
            b.setToolTipText(tracers[i].info().name());
            b.putClientProperty("JButton.buttonType", "roundRect");
            b.addActionListener(e -> selectAlgorithm(k));
            group.add(b);
            bar.add(b);
            algoButtons[i] = b;
        }
        algoButtons[0].setSelected(true);
        bar.add(Box.createHorizontalStrut(18));

        JButton first = small("⏮", "First step (Home)", () -> go(0));
        JButton back = small("◀", "Previous step (←)", () -> go(index - 1));
        JButton next = small("▶", "Next step (→)", () -> go(index + 1));
        JButton last = small("⏭", "Last step (End)", () -> go(steps.size() - 1));
        play.setToolTipText("Play / pause (Space)");
        play.putClientProperty("JButton.buttonType", "roundRect");
        play.addActionListener(e -> togglePlay());
        play.setName("steps.play");
        bar.add(first);
        bar.add(back);
        bar.add(play);
        bar.add(next);
        bar.add(last);

        slider.setPreferredSize(new Dimension(220, slider.getPreferredSize().height));
        slider.setOpaque(false);
        slider.addChangeListener(e -> {
            if (!updatingSlider) {
                go(slider.getValue());
            }
        });
        bar.add(slider);
        counter.setPreferredSize(new Dimension(92, 20));
        bar.add(counter);
        JLabel speedLabel = new JLabel("Speed");
        Theme.secondary(speedLabel);
        bar.add(speedLabel);
        speed.setPreferredSize(new Dimension(96, speed.getPreferredSize().height));
        speed.setOpaque(false);
        speed.addChangeListener(e -> timer.setDelay(speedDelay()));
        bar.add(speed);

        compare.setBorder(BorderFactory.createEmptyBorder(2, 4, 0, 0));
        compare.setName("steps.compare");
        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.setOpaque(false);
        top.add(bar, BorderLayout.NORTH);
        top.add(compare, BorderLayout.SOUTH);
        return top;
    }

    private JComponent buildCenter() {
        // middle: the picture, with the caption above and "what happens now" below
        Card picture = new Card(new BorderLayout(0, 8));
        caption.setFont(Theme.font(16f, java.awt.Font.BOLD));
        JPanel captionRow = new JPanel(new BorderLayout());
        captionRow.setOpaque(false);
        captionRow.add(caption, BorderLayout.CENTER);
        cost.setFont(Theme.mono(12.5f));
        captionRow.add(cost, BorderLayout.EAST);
        picture.add(captionRow, BorderLayout.NORTH);
        picture.add(new PlainScroll(view), BorderLayout.CENTER);
        stepText.setName("steps.explanation");
        picture.add(stepText, BorderLayout.SOUTH);

        // bottom: explanation of the algorithm + time complexity chart
        Card info = new Card(new BorderLayout(14, 0));
        info.add(new PlainScroll(infoText), BorderLayout.CENTER);
        JPanel chartBox = new JPanel(new BorderLayout(0, 4));
        chartBox.setOpaque(false);
        JLabel chartTitle = new JLabel("Time complexity");
        chartTitle.setFont(chartTitle.getFont().deriveFont(java.awt.Font.BOLD));
        chartBox.add(chartTitle, BorderLayout.NORTH);
        chartBox.add(chart, BorderLayout.CENTER);
        chartBox.setPreferredSize(new Dimension(270, 200));
        info.add(chartBox, BorderLayout.EAST);
        info.setName("steps.info");

        JSplitPane left = new JSplitPane(JSplitPane.VERTICAL_SPLIT, picture, info);
        left.setResizeWeight(0.64);
        left.setBorder(null);
        left.setOpaque(false);
        left.setContinuousLayout(true);

        // right: the code, the active line highlighted, and the variables
        Card codeCard = new Card(new BorderLayout(0, 8));
        codeCard.setName("steps.code");
        codeTitle.setFont(codeTitle.getFont().deriveFont(java.awt.Font.BOLD));
        codeCard.add(codeTitle, BorderLayout.NORTH);
        codeCard.add(new PlainScroll(code), BorderLayout.CENTER);
        JPanel varBox = new JPanel(new BorderLayout(0, 4));
        varBox.setOpaque(false);
        JLabel varTitle = new JLabel("Variables");
        varTitle.setFont(varTitle.getFont().deriveFont(java.awt.Font.BOLD));
        varBox.add(varTitle, BorderLayout.NORTH);
        varBox.add(variables, BorderLayout.CENTER);
        codeCard.add(varBox, BorderLayout.SOUTH);
        codeCard.setPreferredSize(new Dimension(500, 400));
        codeCard.setMinimumSize(new Dimension(300, 200));

        left.setPreferredSize(new Dimension(600, 400));
        left.setMinimumSize(new Dimension(420, 300));
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, codeCard);
        split.setResizeWeight(1.0);
        split.setBorder(null);
        split.setOpaque(false);
        split.setContinuousLayout(true);
        return split;
    }

    private static JEditorPane html() {
        JEditorPane p = new JEditorPane("text/html", "");
        p.setEditable(false);
        p.setOpaque(false);
        p.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        return p;
    }

    private static JButton small(String text, String tip, Runnable action) {
        JButton b = new JButton(text);
        b.setToolTipText(tip);
        b.putClientProperty("JButton.buttonType", "roundRect");
        b.addActionListener(e -> action.run());
        return b;
    }

    private void installKeys() {
        bind("LEFT", "prev", () -> go(index - 1));
        bind("RIGHT", "next", () -> go(index + 1));
        bind("HOME", "first", () -> go(0));
        bind("END", "last", () -> go(steps.size() - 1));
        bind("SPACE", "play", this::togglePlay);
    }

    private void bind(String key, String name, Runnable r) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                // do not steal the arrow keys while someone types in the text box
                java.awt.Component f = java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
                if (!isShowing() || f instanceof javax.swing.text.JTextComponent t && t.isEditable()) {
                    return;
                }
                r.run();
            }
        });
    }

    // ---------- behaviour ----------

    private void selectAlgorithm(int k) {
        tracer = tracers[k];
        algoButtons[k].setSelected(true);
        stop();
        retrace();
    }

    /** Called when the text changes. */
    private void reload() {
        stop();
        String text = state.getAnalysis().text();
        if (text == null) {
            input = new int[0];
        } else {
            input = text.codePoints().limit(Tracer.MAX_SYMBOLS).toArray();
        }
        updateComparison(text == null);
        retrace();
    }

    private void retrace() {
        steps = input.length == 0 ? List.of() : tracer.trace(input);
        AlgorithmInfo info = tracer.info();
        code.setCode(info.code());
        codeTitle.setText("Code — " + info.name());
        chart.setSelected(info.bigO());
        infoText.setText(infoHtml(info));
        SwingUtilities.invokeLater(() -> infoText.scrollRectToVisible(new java.awt.Rectangle(0, 0, 1, 1)));
        updatingSlider = true;
        slider.setMaximum(Math.max(0, steps.size() - 1));
        updatingSlider = false;
        index = -1;
        go(0);
    }

    private void go(int i) {
        if (steps.isEmpty()) {
            index = 0;
            view.show(null, input);
            code.setActive(new int[0]);
            caption.setText(state.getAnalysis().text() == null
                    ? "Step by Step works on typed text"
                    : "Type some text above to start");
            cost.setText("");
            stepText.setText(bodyHtml(state.getAnalysis().text() == null
                    ? "You opened a file. Type or paste a short text in the box above (or press <b>Try an example</b>) to watch the algorithm step by step."
                    : "The first " + Tracer.MAX_SYMBOLS + " characters of your text are used, so each step stays easy to follow."));
            variables.setText(bodyHtml("<i>none yet</i>"));
            counter.setText("Step 0 / 0");
            return;
        }
        int clamped = Math.max(0, Math.min(steps.size() - 1, i));
        if (clamped == index) {
            return;
        }
        index = clamped;
        TraceStep s = steps.get(index);
        view.show(s, input);
        code.setActive(s.lines());
        caption.setText("Step " + (index + 1) + ":  " + stripTags(s.title()));
        cost.setText(s.cost() == null || s.cost().isEmpty() ? "" : "cost: " + s.cost());
        stepText.setText(bodyHtml(s.explanation()));
        variables.setText(variablesHtml(s.variables()));
        counter.setText("Step " + (index + 1) + " / " + steps.size());
        updatingSlider = true;
        slider.setValue(index);
        updatingSlider = false;
        if (index == steps.size() - 1) {
            stop();
        }
    }

    private void togglePlay() {
        if (timer.isRunning()) {
            stop();
        } else if (!steps.isEmpty()) {
            if (index >= steps.size() - 1) {
                index = -1;
                go(0);
            }
            timer.setDelay(speedDelay());
            timer.start();
            play.setText("⏸  Pause");
        }
    }

    private void stop() {
        timer.stop();
        play.setText("▶  Play");
    }

    private void tick() {
        if (index >= steps.size() - 1) {
            stop();
        } else {
            go(index + 1);
        }
    }

    private int speedDelay() {
        return 2200 / speed.getValue() + 60;   // 1 → 2.3 s, 10 → 0.28 s
    }

    private void updateComparison(boolean file) {
        if (file || input.length == 0) {
            compare.setText(" ");
            return;
        }
        long original = 0;
        for (int c : input) {
            original += huffman.core.Symbols.originalBitLength(c, false);
        }
        long[] bits = new long[tracers.length];
        int best = 0;
        for (int i = 0; i < tracers.length; i++) {
            bits[i] = tracers[i].encodedBits(input);
            if (bits[i] < bits[best]) {
                best = i;
            }
        }
        StringBuilder sb = new StringBuilder("<html>Size of the first " + input.length + " characters:&nbsp; Original <b>"
                + original + " bits</b>");
        for (int i = 0; i < tracers.length; i++) {
            String part = names[i] + " " + bits[i] + " bits";
            sb.append(" &nbsp;·&nbsp; ");
            if (i == best && bits[i] < original) {
                sb.append("<b><span style='color:").append(hex(Theme.good())).append("'>★ ").append(part).append("</span></b>");
            } else {
                sb.append(part);
            }
        }
        sb.append("</html>");
        compare.setText(sb.toString());
    }

    // ---------- html ----------

    private String bodyHtml(String inner) {
        return "<html><body style='font-size:12.5pt'>" + inner + "</body></html>";
    }

    private String infoHtml(AlgorithmInfo info) {
        StringBuilder sb = new StringBuilder();
        sb.append("<b style='font-size:14pt'>").append(info.name()).append("</b>");
        sb.append("<p>").append(info.summary()).append("</p>");
        sb.append("<b>How it works:</b><ol style='margin-top:2px'>");
        for (String s : info.howItWorks()) {
            sb.append("<li>").append(s).append("</li>");
        }
        sb.append("</ol><b>Time complexity:</b> <span style='color:").append(hex(Theme.accent())).append("'><b>")
                .append(info.bigO()).append("</b></span>");
        sb.append("<table cellspacing='0' cellpadding='2'>");
        for (String[] row : info.complexity()) {
            sb.append("<tr><td>• ").append(row[0]).append("</td><td>&nbsp;&nbsp;<code>").append(row[1]).append("</code></td></tr>");
        }
        sb.append("</table>");
        sb.append("<p><b>Space complexity:</b> <code>").append(info.space()).append("</code></p>");
        sb.append("<b>Data structures used:</b><ul style='margin-top:2px'>");
        for (String s : info.structures()) {
            sb.append("<li>").append(s).append("</li>");
        }
        sb.append("</ul>");
        return "<html><body style='font-size:12pt'>" + sb + "</body></html>";
    }

    private String variablesHtml(Map<String, String> vars) {
        if (vars == null || vars.isEmpty()) {
            return bodyHtml("<i>none yet</i>");
        }
        StringBuilder sb = new StringBuilder("<table cellspacing='0' cellpadding='1'>");
        String c = hex(Theme.accent());
        for (Map.Entry<String, String> e : vars.entrySet()) {
            sb.append("<tr><td><code>").append(esc(e.getKey())).append("</code></td><td>&nbsp;=&nbsp;</td><td><code><b style='color:")
                    .append(c).append("'>").append(esc(e.getValue())).append("</b></code></td></tr>");
        }
        sb.append("</table>");
        return bodyHtml(sb.toString());
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String stripTags(String s) {
        return s.replaceAll("<[^>]*>", "");
    }

    private static String hex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    @Override
    public void updateUI() {
        super.updateUI();
        // colors inside the html depend on the theme
        if (infoText != null && tracer != null) {
            infoText.setText(infoHtml(tracer.info()));
            int keep = index;
            index = -1;
            go(keep);
            String text = state.getAnalysis().text();
            updateComparison(text == null);
        }
    }

    /** For tests: the steps of the selected algorithm. */
    int stepCount() {
        return steps.size();
    }

    int stepIndex() {
        return index;
    }

    void selectForTest(int algorithm) {
        selectAlgorithm(algorithm);
    }
}
