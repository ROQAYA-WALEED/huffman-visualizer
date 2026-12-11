package huffman.gui;

import huffman.core.FrequencyTable;
import huffman.core.HuffmanTree;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.PlainDocument;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** The main window: text input at the top, the five views as tabs below. */
public final class MainFrame extends JFrame {

    /** Text files bigger than this are analysed as bytes instead of being loaded into the text box. */
    private static final long MAX_TEXT_FILE = 500_000;

    private static final String[][] EXAMPLES = {
        {"abracadabra", "abracadabra"},
        {"mississippi river", "mississippi river"},
        {"A pangram", "The quick brown fox jumps over the lazy dog"},
        {"Very uneven", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaabbbbbbbbbbbbccccccdddeef"},
        {"Every letter once", "abcdefghijklmnop"},
        {"One letter only", "zzzzzzzz"},
        {"Arabic", "مرحبا بالعالم، هياكل البيانات ممتعة"},
        {"Code", "for (int i = 0; i < n; i++) {\n    sum += a[i];\n}"},
        {"Emoji", "I ❤️ data structures 😀😀🎉"},
    };

    private final AppState state = new AppState();
    private final JTextArea input = new JTextArea(3, 40);
    private final JLabel summary = new JLabel(" ");
    private final JTabbedPane tabs = new FadingTabs();
    private final Timer debounce;
    private boolean dark = true;

    public MainFrame() {
        super("Huffman Coding Visualizer");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setIconImages(List.of(icon(16), icon(32), icon(64)));

        debounce = new Timer(250, e -> analyzeText());
        debounce.setRepeats(false);

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildHeader(), BorderLayout.NORTH);

        tabs.putClientProperty("JTabbedPane.tabAreaInsets", new java.awt.Insets(0, 16, 0, 0));
        tabs.addTab("①  Frequency Analyzer", new FrequencyPanel(state));
        tabs.addTab("②  Huffman Tree", new TreePanel(state));
        tabs.addTab("③  Encoding Table", new EncodingPanel(state));
        tabs.addTab("④  Compress Files", new CompressPanel(state, () -> tabs.setSelectedIndex(0)));
        tabs.addTab("⑤  Step by Step", new StepByStepPanel(state));
        tabs.setToolTipTextAt(0, "Step 1: count how often each symbol appears");
        tabs.setToolTipTextAt(1, "Step 2: build the tree by joining the two smallest nodes");
        tabs.setToolTipTextAt(2, "Step 3: read each symbol's code from the tree");
        tabs.setToolTipTextAt(3, "Use Huffman coding on real files");
        tabs.setToolTipTextAt(4, "Walk through Huffman, RLE and LZW one step at a time, with the code");
        root.add(tabs, BorderLayout.CENTER);
        setContentPane(root);

        state.onAnalysis(this::updateSummary);
        setInputText(EXAMPLES[0][1]);
        analyzeText();

        setMinimumSize(new Dimension(1120, 720));
        setSize(1320, 900);
        setLocationRelativeTo(null);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 8));
        header.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));

        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        JLabel title = new JLabel("Huffman Coding Visualizer");
        title.setFont(Theme.font(22f, Font.BOLD));
        JLabel subtitle = new JLabel("Type anything and watch how Huffman coding compresses it, step by step.");
        Theme.secondary(subtitle);
        titles.add(title);
        titles.add(subtitle);

        JButton welcomeButton = new JButton("?  Welcome");
        welcomeButton.setToolTipText("What is Huffman coding? Open the welcome screen");
        welcomeButton.addActionListener(e -> showWelcome());
        JButton tourButton = new JButton("Explain it to me");
        tourButton.setToolTipText("A guided tour of every part of the window");
        tourButton.addActionListener(e -> startTour());
        JButton themeButton = new JButton("☀  Light mode");
        themeButton.addActionListener(e -> {
            dark = !dark;
            App.applyTheme(dark);
            themeButton.setText(dark ? "☀  Light mode" : "☾  Dark mode");
            repaint();
        });
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(titles, BorderLayout.WEST);
        JPanel headerButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        headerButtons.setOpaque(false);
        headerButtons.add(welcomeButton);
        headerButtons.add(tourButton);
        headerButtons.add(themeButton);
        top.add(headerButtons, BorderLayout.EAST);
        header.add(top, BorderLayout.NORTH);

        // Input row: text box + buttons.
        input.setLineWrap(true);
        input.setWrapStyleWord(true);
        input.setFont(Theme.font(16f, Font.PLAIN));
        input.putClientProperty("JTextField.placeholderText", "Type or paste some text here…");
        JScrollPane inputScroll = new JScrollPane(input);
        inputScroll.setPreferredSize(new Dimension(400, 76));
        inputScroll.setName("tour.input");

        JComboBox<String> examples = new JComboBox<>();
        examples.setName("tour.examples");
        examples.addItem("Try an example…");
        for (String[] ex : EXAMPLES) {
            examples.addItem(ex[0]);
        }
        examples.addActionListener(e -> {
            int i = examples.getSelectedIndex();
            if (i > 0) {
                setInputText(EXAMPLES[i - 1][1]);
                examples.setSelectedIndex(0);
            }
        });
        JButton openText = new JButton("Open text file…");
        openText.setToolTipText("Load a text file (UTF-8) into the box");
        openText.addActionListener(e -> openTextFile());
        JButton analyzeFile = new JButton("Analyze any file…");
        analyzeFile.setToolTipText("Count the bytes of any file (image, PDF, …) and build its Huffman tree");
        analyzeFile.addActionListener(e -> chooseAndAnalyzeBytes());
        JButton clear = new JButton("Clear");
        clear.addActionListener(e -> setInputText(""));

        JPanel buttons = new JPanel(new GridLayout(2, 2, 6, 6));
        buttons.setOpaque(false);
        buttons.add(examples);
        buttons.add(clear);
        buttons.add(openText);
        buttons.add(analyzeFile);

        JPanel inputRow = new JPanel(new BorderLayout(10, 0));
        inputRow.setOpaque(false);
        inputRow.add(inputScroll, BorderLayout.CENTER);
        inputRow.add(buttons, BorderLayout.EAST);

        JPanel inputBlock = new JPanel(new BorderLayout(0, 6));
        inputBlock.setOpaque(false);
        inputBlock.add(inputRow, BorderLayout.CENTER);
        summary.setFont(Theme.font(13.5f, Font.PLAIN));
        summary.setName("tour.summary");
        inputBlock.add(summary, BorderLayout.SOUTH);
        header.add(inputBlock, BorderLayout.CENTER);
        return header;
    }

    /**
     * Replaces the text in the box. We start a fresh document each time: once a Swing document has
     * held right-to-left text (e.g. Arabic) it switches to a much slower layout mode for good.
     */
    private void setInputText(String text) {
        PlainDocument doc = new PlainDocument();
        doc.addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                debounce.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                debounce.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                debounce.restart();
            }
        });
        input.setDocument(doc);
        input.setText(text);
        input.setCaretPosition(0);
    }

    /** Shows the welcome screen (also called once at startup). */
    public void showWelcome() {
        new WelcomeDialog(this, this::tryExample, this::startTour).setVisible(true);
    }

    /** Opens the welcome screen after the window appears, unless the user turned it off. */
    public void showWelcomeIfWanted() {
        if (WelcomeDialog.shouldShowAtStartup()) {
            javax.swing.SwingUtilities.invokeLater(this::showWelcome);
        }
    }

    /** Loads "abracadabra" and plays the tree animation. */
    private void tryExample() {
        setInputText(EXAMPLES[0][1]);
        analyzeText();
        tabs.setSelectedIndex(1);
        javax.swing.SwingUtilities.invokeLater(() -> {
            for (TreeCanvas canvas : findAll(getContentPane(), TreeCanvas.class)) {
                canvas.play();
            }
        });
    }

    private void startTour() {
        new TourOverlay(this, tabs).start();
    }

    private static <T> List<T> findAll(java.awt.Container root, Class<T> type) {
        List<T> out = new java.util.ArrayList<>();
        for (java.awt.Component c : root.getComponents()) {
            if (type.isInstance(c)) {
                out.add(type.cast(c));
            }
            if (c instanceof java.awt.Container inner) {
                out.addAll(findAll(inner, type));
            }
        }
        return out;
    }

    private void analyzeText() {
        state.setAnalysis(Analysis.ofText(input.getText()));
    }

    private void updateSummary(Analysis a) {
        if (a.isEmpty()) {
            summary.setText("<html>Nothing to analyse yet.</html>");
            return;
        }
        FrequencyTable t = a.table();
        HuffmanTree tree = a.tree();
        long before = t.originalBits();
        long after = tree.encodedBits();
        String source = a.text() == null
                ? "Showing the bytes of <b>" + FrequencyChart.escape(a.title()) + "</b> (" + Format.bytes(t.getTotal())
                    + "). Type in the box to go back to text. &nbsp;"
                : "";
        summary.setText("<html>" + source + "<b>" + Format.number(t.getTotal()) + "</b> " + a.unit() + "s, <b>"
                + t.getDistinct() + "</b> different &nbsp;→&nbsp; <b>" + Format.number(after) + " bits</b> instead of "
                + Format.number(before) + " &nbsp;(<b>" + Format.percent(100.0 * (before - after) / before)
                + "</b> smaller)</html>");
    }

    private void openTextFile() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = chooser.getSelectedFile();
        if (f.length() > MAX_TEXT_FILE) {
            int answer = JOptionPane.showConfirmDialog(this, f.getName() + " is " + Format.bytes(f.length())
                    + ", too big for the text box.\nAnalyze its bytes instead?", "Big file", JOptionPane.YES_NO_OPTION);
            if (answer == JOptionPane.YES_OPTION) {
                analyzeBytes(f);
            }
            return;
        }
        try {
            byte[] bytes = Files.readAllBytes(f.toPath());
            String text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
            if (!text.isEmpty() && text.charAt(0) == '﻿') {
                text = text.substring(1);        // drop the byte order mark
            }
            setInputText(text);
        } catch (CharacterCodingException e) {
            int answer = JOptionPane.showConfirmDialog(this, f.getName() + " is not a UTF-8 text file.\n"
                    + "Analyze its bytes instead?", "Not text", JOptionPane.YES_NO_OPTION);
            if (answer == JOptionPane.YES_OPTION) {
                analyzeBytes(f);
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Could not read the file:\n" + e.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void chooseAndAnalyzeBytes() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            analyzeBytes(chooser.getSelectedFile());
        }
    }

    /** Counts the bytes of a file in the background and shows its tree. */
    private void analyzeBytes(File f) {
        summary.setText("Reading " + f.getName() + "…");
        new SwingWorker<HuffmanTree, Void>() {
            @Override
            protected HuffmanTree doInBackground() throws IOException {
                try (InputStream in = new BufferedInputStream(new FileInputStream(f))) {
                    return new HuffmanTree(FrequencyTable.fromStream(in, null, f.length()));
                }
            }

            @Override
            protected void done() {
                try {
                    debounce.stop();
                    state.setAnalysis(new Analysis(f.getName(), get(), null));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    updateSummary(state.getAnalysis());
                    JOptionPane.showMessageDialog(MainFrame.this, "Could not read the file:\n"
                            + e.getCause().getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    /** A tiny tree drawing used as the window icon. */
    private static Image icon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double s = size / 32.0;
        g.setColor(new Color(0xF47230));
        g.setStroke(new java.awt.BasicStroke((float) (2.2 * s)));
        g.drawLine((int) (16 * s), (int) (7 * s), (int) (7 * s), (int) (24 * s));
        g.drawLine((int) (16 * s), (int) (7 * s), (int) (25 * s), (int) (24 * s));
        g.setColor(new Color(0x257DE0));
        int r = (int) Math.round(7 * s);
        g.fillOval((int) (16 * s) - r, (int) (7 * s) - r, 2 * r, 2 * r);
        g.fillOval((int) (7 * s) - r, (int) (24 * s) - r, 2 * r, 2 * r);
        g.fillOval((int) (25 * s) - r, (int) (24 * s) - r, 2 * r, 2 * r);
        g.dispose();
        return img;
    }
}
