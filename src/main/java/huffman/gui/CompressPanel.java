package huffman.gui;

import huffman.core.HuffmanFileCompressor;
import huffman.core.ProgressListener;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.TransferHandler;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.datatransfer.DataFlavor;
import java.awt.geom.RoundRectangle2D;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;

/** Tab 4: compress and decompress real files, with progress, and check the result. */
public final class CompressPanel extends JPanel {

    private final AppState state;
    private final Runnable showVisualizer;

    private File toCompress;
    private File toDecompress;
    private final JLabel compressFileLabel = new JLabel("No file chosen");
    private final JLabel decompressFileLabel = new JLabel("No file chosen");
    private final JButton compressButton = new JButton("Compress…");
    private final JButton decompressButton = new JButton("Decompress…");
    private final JProgressBar progress = new JProgressBar(0, 1000);
    private final JLabel progressLabel = new JLabel(" ");
    private final JButton cancelButton = new JButton("Cancel");
    private final ResultView resultView = new ResultView();
    private final JButton visualizeButton = new JButton("See this file's frequencies and tree →");
    private SwingWorker<?, ?> worker;
    private HuffmanFileCompressor.Result lastResult;

    public CompressPanel(AppState state, Runnable showVisualizer) {
        super(new BorderLayout(0, 12));
        this.state = state;
        this.showVisualizer = showVisualizer;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));

        JPanel cards = new JPanel(new GridLayout(1, 2, 12, 0));
        cards.setOpaque(false);
        cards.setName("tour.compress");
        cards.add(buildCompressCard());
        cards.add(buildDecompressCard());
        add(cards, BorderLayout.NORTH);

        Card resultCard = new Card(new BorderLayout(0, 10));
        JPanel progressRow = new JPanel(new BorderLayout(8, 0));
        progressRow.setOpaque(false);
        progress.setStringPainted(true);
        progress.setString("");
        cancelButton.setEnabled(false);
        cancelButton.addActionListener(e -> {
            if (worker != null) {
                worker.cancel(true);
            }
        });
        progressRow.add(progressLabel, BorderLayout.NORTH);
        progressRow.add(progress, BorderLayout.CENTER);
        progressRow.add(cancelButton, BorderLayout.EAST);
        resultCard.add(progressRow, BorderLayout.NORTH);
        resultCard.add(resultView, BorderLayout.CENTER);
        visualizeButton.setVisible(false);
        visualizeButton.addActionListener(e -> {
            if (lastResult != null) {
                state.setAnalysis(new Analysis(lastResult.getOriginalName(), lastResult.getTree(), null));
                showVisualizer.run();
            }
        });
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        south.setOpaque(false);
        south.add(visualizeButton);
        resultCard.add(south, BorderLayout.SOUTH);
        add(resultCard, BorderLayout.CENTER);
    }

    private JComponent buildCompressCard() {
        Card card = new Card(null);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Compress a file");
        title.setFont(Theme.font(16f, Font.BOLD));
        JLabel hint = new JLabel("<html>Any file type works. Text compresses well; photos, videos and zip files "
                + "are already compressed and will not get smaller.</html>");
        Theme.secondary(hint);
        JButton choose = new JButton("Choose file…");
        choose.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(toCompress);
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                setCompressFile(chooser.getSelectedFile());
            }
        });
        compressButton.setEnabled(false);
        compressButton.putClientProperty("JButton.buttonType", "default");
        compressButton.addActionListener(e -> compress());
        addRows(card, title, hint, dropZone("Drop a file here", this::setCompressFile),
                compressFileLabel, buttons(choose, compressButton));
        return card;
    }

    private JComponent buildDecompressCard() {
        Card card = new Card(null);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Decompress a .huf file");
        title.setFont(Theme.font(16f, Font.BOLD));
        JLabel hint = new JLabel("<html>Gives back the exact original file. "
                + "Its original name is stored inside the .huf file.</html>");
        Theme.secondary(hint);
        JButton choose = new JButton("Choose .huf file…");
        choose.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(toDecompress);
            chooser.setFileFilter(new FileNameExtensionFilter("Huffman compressed files (*.huf)", "huf"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                setDecompressFile(chooser.getSelectedFile());
            }
        });
        decompressButton.setEnabled(false);
        decompressButton.putClientProperty("JButton.buttonType", "default");
        decompressButton.addActionListener(e -> decompress());
        addRows(card, title, hint, dropZone("Drop a .huf file here", this::setDecompressFile),
                decompressFileLabel, buttons(choose, decompressButton));
        return card;
    }

    private static void addRows(JPanel panel, JComponent... rows) {
        for (int i = 0; i < rows.length; i++) {
            rows[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            panel.add(rows[i]);
            if (i < rows.length - 1) {
                panel.add(Box.createVerticalStrut(8));
            }
        }
    }

    private static JPanel buttons(JButton... buttons) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        for (JButton b : buttons) {
            row.add(b);
            row.add(Box.createHorizontalStrut(8));
        }
        return row;
    }

    /** A dashed box that accepts a dropped file. */
    private JComponent dropZone(String text, java.util.function.Consumer<File> onFile) {
        JLabel zone = new JLabel(text, JLabel.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.smooth(g2);
                g2.setColor(Theme.border());
                g2.setStroke(new java.awt.BasicStroke(1.5f, java.awt.BasicStroke.CAP_ROUND,
                        java.awt.BasicStroke.JOIN_ROUND, 1f, new float[] {6f, 5f}, 0f));
                g2.draw(new RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3, 12, 12));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        Theme.secondary(zone);
        zone.setPreferredSize(new Dimension(300, 64));
        zone.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        zone.setTransferHandler(new TransferHandler() {
            @Override
            public boolean canImport(TransferSupport support) {
                return support.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
            }

            @Override
            public boolean importData(TransferSupport support) {
                try {
                    @SuppressWarnings("unchecked")
                    List<File> files = (List<File>) support.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                    if (!files.isEmpty() && files.get(0).isFile()) {
                        onFile.accept(files.get(0));
                        return true;
                    }
                } catch (Exception ignored) {
                    // not a file: ignore the drop
                }
                return false;
            }
        });
        return zone;
    }

    private void setCompressFile(File f) {
        if (!f.isFile() || !f.canRead()) {
            error("Cannot read this file:\n" + f);
            return;
        }
        toCompress = f;
        compressFileLabel.setText("<html><b>" + FrequencyChart.escape(f.getName()) + "</b> &nbsp;("
                + Format.bytes(f.length()) + ")</html>");
        compressButton.setEnabled(!isBusy());
    }

    private void setDecompressFile(File f) {
        try {
            String original = HuffmanFileCompressor.readOriginalName(f);
            toDecompress = f;
            decompressFileLabel.setText("<html><b>" + FrequencyChart.escape(f.getName()) + "</b> ("
                    + Format.bytes(f.length()) + ") &nbsp;→ original: " + FrequencyChart.escape(original) + "</html>");
            decompressButton.setEnabled(!isBusy());
        } catch (IOException e) {
            error(f.getName() + ":\n" + e.getMessage());
        }
    }

    private boolean isBusy() {
        return worker != null && !worker.isDone();
    }

    // ------------------------------------------------------------ compress

    private void compress() {
        File input = toCompress;
        JFileChooser chooser = new JFileChooser(input.getParentFile());
        chooser.setDialogTitle("Save the compressed file as");
        chooser.setSelectedFile(new File(input.getParentFile(), input.getName() + HuffmanFileCompressor.EXTENSION));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File output = chooser.getSelectedFile();
        if (output.getAbsoluteFile().equals(input.getAbsoluteFile())) {
            error("Please choose a different file name: the output would overwrite the input.");
            return;
        }
        if (output.exists() && !confirmOverwrite(output)) {
            return;
        }
        run("Compressing " + input.getName(), new Task() {
            boolean verified;

            @Override
            HuffmanFileCompressor.Result work(ProgressListener p) throws IOException {
                HuffmanFileCompressor.Result r = HuffmanFileCompressor.compress(input, output, f -> p.onProgress(f * 0.7));
                // Check our work: decompress to a temporary file and compare byte by byte.
                File check = File.createTempFile("huffman-check", ".tmp");
                try {
                    HuffmanFileCompressor.decompress(output, check, f -> p.onProgress(0.7 + f * 0.25));
                    verified = sameContent(input, check);
                } finally {
                    check.delete();
                }
                p.onProgress(1);
                return r;
            }

            @Override
            void done(HuffmanFileCompressor.Result r) {
                resultView.showCompressed(r, output, verified);
                visualizeButton.setVisible(true);
                setDecompressFile(output);
            }
        });
    }

    // ------------------------------------------------------------ decompress

    private void decompress() {
        File input = toDecompress;
        String original;
        try {
            original = HuffmanFileCompressor.readOriginalName(input);
        } catch (IOException e) {
            error(e.getMessage());
            return;
        }
        File suggestion = new File(input.getParentFile(), original);
        if (suggestion.exists()) {
            suggestion = new File(input.getParentFile(), restoredName(original));
        }
        JFileChooser chooser = new JFileChooser(input.getParentFile());
        chooser.setDialogTitle("Save the restored file as");
        chooser.setSelectedFile(suggestion);
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File output = chooser.getSelectedFile();
        if (output.getAbsoluteFile().equals(input.getAbsoluteFile())) {
            error("Please choose a different file name: the output would overwrite the input.");
            return;
        }
        if (output.exists() && !confirmOverwrite(output)) {
            return;
        }
        run("Decompressing " + input.getName(), new Task() {
            @Override
            HuffmanFileCompressor.Result work(ProgressListener p) throws IOException {
                return HuffmanFileCompressor.decompress(input, output, p);
            }

            @Override
            void done(HuffmanFileCompressor.Result r) {
                resultView.showDecompressed(r, output);
                visualizeButton.setVisible(true);
            }
        });
    }

    /** "report.txt" -> "report (restored).txt". */
    static String restoredName(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) + " (restored)" + name.substring(dot) : name + " (restored)";
    }

    // ------------------------------------------------------------ background work

    private abstract static class Task {
        abstract HuffmanFileCompressor.Result work(ProgressListener p) throws IOException;

        abstract void done(HuffmanFileCompressor.Result r);
    }

    /** Runs the task in the background so the window never freezes. */
    private void run(String label, Task task) {
        setBusy(true, label);
        SwingWorker<HuffmanFileCompressor.Result, Void> w = new SwingWorker<>() {
            @Override
            protected HuffmanFileCompressor.Result doInBackground() throws Exception {
                return task.work(f -> {
                    int value = (int) Math.round(f * 1000);
                    SwingUtilities.invokeLater(() -> {
                        progress.setValue(value);
                        progress.setString(Format.decimal(value / 10.0, 0) + "%");
                    });
                });
            }

            @Override
            protected void done() {
                setBusy(false, " ");
                try {
                    HuffmanFileCompressor.Result r = get();
                    lastResult = r;
                    progress.setValue(1000);
                    progress.setString("Done");
                    task.done(r);
                } catch (CancellationException e) {
                    progress.setValue(0);
                    progress.setString("Cancelled");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    progress.setValue(0);
                    progress.setString("Failed");
                    Throwable cause = e.getCause();
                    if (!(cause instanceof ProgressListener.CancelledException)) {
                        error(cause.getMessage() == null ? cause.toString() : cause.getMessage());
                    }
                }
            }
        };
        worker = w;
        w.execute();
    }

    private void setBusy(boolean busy, String label) {
        progressLabel.setText(label);
        cancelButton.setEnabled(busy);
        compressButton.setEnabled(!busy && toCompress != null);
        decompressButton.setEnabled(!busy && toDecompress != null);
        if (busy) {
            progress.setValue(0);
            progress.setString("0%");
            visualizeButton.setVisible(false);
        }
    }

    private boolean confirmOverwrite(File f) {
        return JOptionPane.showConfirmDialog(this, f.getName() + " already exists. Replace it?",
                "Replace file", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Something went wrong", JOptionPane.ERROR_MESSAGE);
    }

    static boolean sameContent(File a, File b) throws IOException {
        if (a.length() != b.length()) {
            return false;
        }
        try (InputStream x = new BufferedInputStream(new FileInputStream(a));
             InputStream y = new BufferedInputStream(new FileInputStream(b))) {
            int c;
            while ((c = x.read()) != -1) {
                if (c != y.read()) {
                    return false;
                }
            }
            return y.read() == -1;
        }
    }

    /** Shows the sizes before and after, and what is inside the .huf file. */
    private static final class ResultView extends JComponent {
        private static final String[] HOW_IT_WORKS = {
            "How file compression works:",
            "1.  Read the file once and count every byte value (0 to 255).",
            "2.  Build the Huffman tree from those counts, exactly like in the Huffman Tree tab.",
            "3.  Write a small header and the frequency table, so the tree can be rebuilt later.",
            "4.  Read the file again and write each byte's code. 8 code bits are packed into 1 byte.",
            "Decompressing rebuilds the same tree from the table, then walks it bit by bit: 0 = left, 1 = right.",
        };

        private String headline = "Choose a file to compress or decompress.";
        private String detail = "";
        private boolean good = true;
        private long before = -1;
        private long after = -1;
        private String beforeLabel = "";
        private String afterLabel = "";
        private long[] parts;                 // header, frequency table, encoded data (bytes)
        private final Animator animator = new Animator();
        private double grow = 1;

        ResultView() {
            setPreferredSize(new Dimension(400, 260));
        }

        void showCompressed(HuffmanFileCompressor.Result r, File output, boolean verified) {
            double saved = r.savedPercent();
            good = verified;
            headline = verified ? "✓ Compressed and verified" : "✗ Compressed, but the check failed";
            String sizeNote = saved >= 0
                    ? "The file is " + Format.percent(saved) + " smaller."
                    : "The file got " + Format.percent(-saved) + " bigger: its bytes are already evenly spread "
                    + "(or it is so small that the frequency table outweighs the savings).";
            detail = sizeNote + " Saved as " + output.getName() + " in " + r.getMillis() + " ms."
                    + (verified ? " Decompressing it gives back exactly the same bytes." : "");
            long header = HuffmanFileCompressor.headerBytes(r.getOriginalName());
            long table = HuffmanFileCompressor.tableBytes(r.getTree().getFrequencies().getDistinct());
            parts = new long[] {header, table, Math.max(0, r.getCompressedBytes() - header - table)};
            set(r.getOriginalBytes(), r.getCompressedBytes(), "Original", "Compressed");
        }

        void showDecompressed(HuffmanFileCompressor.Result r, File output) {
            good = true;
            headline = "✓ Decompressed";
            detail = "Restored " + output.getName() + " in " + r.getMillis() + " ms. The checksum matches, "
                    + "so it is identical to the original.";
            parts = null;
            set(r.getCompressedBytes(), r.getOriginalBytes(), "Compressed", "Restored");
        }

        private void set(long b, long a, String bl, String al) {
            before = b;
            after = a;
            beforeLabel = bl;
            afterLabel = al;
            animator.start(800, t -> {
                grow = Animator.easeOut(t);
                repaint();
            }, null);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            int width = getWidth();
            int textWidth = width;
            g2.setFont(Theme.font(18f, Font.BOLD));
            g2.setColor(before < 0 ? Theme.text() : good ? Theme.good() : Theme.bad());
            int y = g2.getFontMetrics().getAscent() + 4;
            if (before < 0) {
                g2.setFont(Theme.font(15f, Font.BOLD));
                g2.drawString(HOW_IT_WORKS[0], 0, y);
                g2.setFont(Theme.font(13.5f, Font.PLAIN));
                for (int i = 1; i < HOW_IT_WORKS.length; i++) {
                    g2.setColor(i == HOW_IT_WORKS.length - 1 ? Theme.textSecondary() : Theme.text());
                    y = drawWrapped(g2, HOW_IT_WORKS[i], 0, y + (i == HOW_IT_WORKS.length - 1 ? 30 : 24), width);
                }
                g2.dispose();
                return;
            }
            g2.drawString(headline, 0, y);
            if (parts != null && before > 0) {
                // The saving in big letters, top right.
                double saved = 100.0 * (before - after) / before;
                g2.setFont(Theme.font(40f, Font.BOLD));
                String big = Format.percent(saved * grow);
                java.awt.FontMetrics bfm = g2.getFontMetrics();
                g2.setColor(saved >= 0 ? Theme.accent() : Theme.bad());
                g2.drawString(big, width - bfm.stringWidth(big) - 70, bfm.getAscent() - 4);
                g2.setFont(Theme.font(14f, Font.PLAIN));
                g2.setColor(Theme.text());
                g2.drawString(saved >= 0 ? "smaller" : "bigger", width - 64, bfm.getAscent() - 10);
                textWidth = width - bfm.stringWidth(big) - 90;   // keep the text left of the big number
            }
            g2.setFont(Theme.font(13.5f, Font.PLAIN));
            g2.setColor(Theme.text());
            y = drawWrapped(g2, detail, 0, y + 24, textWidth);

            long max = Math.max(1, Math.max(before, after));
            int labelWidth = 130;
            int barArea = Math.max(50, width - labelWidth - 110);
            String[] labels = {beforeLabel, afterLabel};
            long[] values = {before, after};
            y += 12;
            for (int i = 0; i < 2; i++) {
                g2.setFont(Theme.font(13.5f, Font.PLAIN));
                g2.setColor(Theme.text());
                g2.drawString(labels[i], 0, y + 15);
                double w = Math.max(3, (double) values[i] / max * barArea * grow);
                g2.setColor(i == 1 ? Theme.accent() : Theme.series());
                g2.fill(new RoundRectangle2D.Double(labelWidth, y, w, 20, 8, 8));
                g2.setColor(Theme.text());
                g2.setFont(Theme.font(13.5f, Font.BOLD));
                g2.drawString(Format.bytes(values[i]), (float) (labelWidth + w + 8), y + 15);
                y += 30;
            }

            if (parts != null) {
                // Stacked bar: what the .huf file is made of (2px gap between segments).
                y += 10;
                g2.setFont(Theme.font(13.5f, Font.PLAIN));
                g2.setColor(Theme.text());
                g2.drawString("Inside the .huf", 0, y + 15);
                Color[] colors = {Theme.series(), Theme.accent(), Theme.fresh()};
                String[] names = {"Header (name, size, checksum)", "Frequency table", "Encoded bits"};
                long total = Math.max(1, parts[0] + parts[1] + parts[2]);
                double x = labelWidth;
                double full = barArea * grow;
                for (int i = 0; i < 3; i++) {
                    double w = Math.max(4, parts[i] / (double) total * full);
                    g2.setColor(colors[i]);
                    g2.fill(new RoundRectangle2D.Double(x, y, Math.max(2, w - 2), 20, 6, 6));
                    x += w;
                }
                // Legend (identity is never shown by color alone).
                y += 40;
                double lx = labelWidth;
                for (int i = 0; i < 3; i++) {
                    g2.setColor(colors[i]);
                    g2.fill(new RoundRectangle2D.Double(lx, y - 10, 12, 12, 4, 4));
                    String text = names[i] + ": " + Format.bytes(parts[i]);
                    g2.setColor(Theme.text());
                    g2.drawString(text, (float) (lx + 18), y);
                    lx += 18 + g2.getFontMetrics().stringWidth(text) + 24;
                }
            }
            g2.dispose();
        }

        /** Draws text broken into lines that fit the width; returns the y of the last line. */
        private static int drawWrapped(Graphics2D g2, String text, int x, int y, int width) {
            java.awt.FontMetrics fm = g2.getFontMetrics();
            StringBuilder line = new StringBuilder();
            for (String word : text.split(" ")) {
                String candidate = line.length() == 0 ? word : line + " " + word;
                if (fm.stringWidth(candidate) > width - 10 && line.length() > 0) {
                    g2.drawString(line.toString(), x, y);
                    y += fm.getHeight();
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(candidate);
                }
            }
            if (line.length() > 0) {
                g2.drawString(line.toString(), x, y);
            }
            return y;
        }
    }
}
