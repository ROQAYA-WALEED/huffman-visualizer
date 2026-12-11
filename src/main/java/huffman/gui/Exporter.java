package huffman.gui;

import huffman.core.FrequencyTable;
import huffman.core.HuffmanTree;
import huffman.core.Symbols;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Saves the tree as a PNG image, or a PDF report (stats, charts, tree and code table) for presentations.
 * Everything is drawn with the light theme so it prints well.
 */
public final class Exporter {

    private static final int PAGE_W = 1240;    // A4 at 150 dpi
    private static final int PAGE_H = 1754;
    private static final int MARGIN = 90;

    private Exporter() {
    }

    // ------------------------------------------------------------ PNG

    public static void saveTreeImage(Component parent, Analysis a) {
        File file = chooseFile(parent, "huffman-tree.png", "png");
        if (file == null) {
            return;
        }
        try {
            ImageIO.write(renderTree(a, treeZoom(a)), "png", file);
            done(parent, file);
        } catch (IOException | RuntimeException e) {
            fail(parent, e);
        }
    }

    /** Big trees are drawn smaller so the image stays a reasonable size. */
    private static double treeZoom(Analysis a) {
        int leaves = a.tree().getLeaves().size();
        return leaves > 120 ? 0.5 : leaves > 60 ? 0.75 : 1.0;
    }

    /** Draws the finished tree on a white background. */
    static BufferedImage renderTree(Analysis a, double zoom) {
        Theme.setForceLight(true);
        try {
            AppState st = new AppState();
            st.setAnalysis(a);
            TreeCanvas canvas = new TreeCanvas(st);
            canvas.finish();
            canvas.setZoom(zoom);
            Dimension d = canvas.getPreferredSize();
            canvas.setSize(d);
            return paint(canvas, d.width, d.height);
        } finally {
            Theme.setForceLight(false);
        }
    }

    private static BufferedImage paint(JComponent c, int w, int h) {
        BufferedImage img = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        c.setSize(w, h);
        c.paint(g);
        g.dispose();
        return img;
    }

    // ------------------------------------------------------------ PDF

    public static void savePdfReport(Component parent, Analysis a) {
        File file = chooseFile(parent, "huffman-report.pdf", "pdf");
        if (file == null) {
            return;
        }
        try {
            writePdf(file, renderReport(a));
            done(parent, file);
        } catch (IOException | RuntimeException e) {
            fail(parent, e);
        }
    }

    /** Draws the report pages as images. */
    static List<BufferedImage> renderReport(Analysis a) {
        Theme.setForceLight(true);
        try {
            List<BufferedImage> pages = new ArrayList<>();
            FrequencyTable t = a.table();
            HuffmanTree tree = a.tree();
            int contentW = PAGE_W - 2 * MARGIN;

            // ---- Page 1: summary, savings, frequency chart, size comparison.
            BufferedImage page = newPage();
            Graphics2D g = graphics(page);
            int y = MARGIN;
            g.setFont(Theme.font(40f, Font.BOLD));
            g.setColor(Theme.text());
            g.drawString("Huffman Coding Report", MARGIN, y + 34);
            y += 70;
            g.setFont(Theme.font(20f, Font.PLAIN));
            g.setColor(Theme.textSecondary());
            String source = a.text() == null ? "File: " + a.title()
                    : "Text: \"" + shorten(a.text().replace('\n', ' '), 70) + "\"";
            g.drawString(source + "    ·    " + LocalDate.now(), MARGIN, y);
            y += 50;

            if (a.isEmpty()) {
                g.setColor(Theme.text());
                g.drawString("The input is empty.", MARGIN, y + 20);
                g.dispose();
                pages.add(page);
                return pages;
            }

            // Big savings number and before/after bars.
            long before = t.originalBits();
            long after = tree.encodedBits();
            double saved = 100.0 * (before - after) / before;
            g.setFont(Theme.font(72f, Font.BOLD));
            g.setColor(Theme.accent());
            String big = Format.percent(saved);
            g.drawString(big, MARGIN, y + 70);
            int bigW = g.getFontMetrics().stringWidth(big);
            g.setFont(Theme.font(22f, Font.PLAIN));
            g.setColor(Theme.text());
            g.drawString("smaller with Huffman coding", MARGIN + bigW + 20, y + 68);
            y += 110;
            y = bar(g, "Before", before, before, Theme.series(), y, contentW);
            y = bar(g, "After", after, before, Theme.accent(), y, contentW);
            y += 20;

            // Stats grid.
            String[][] stats = {
                {"Total symbols", Format.number(t.getTotal())},
                {"Different symbols", Format.number(t.getDistinct())},
                {"Entropy", Format.decimal(t.entropy(), 3) + " bits/symbol"},
                {"Huffman average", Format.decimal(tree.averageCodeLength(), 3) + " bits/symbol"},
                {"Original size", Format.bits(before)},
                {"Huffman size", Format.bits(after)},
            };
            int colW = contentW / 3;
            for (int i = 0; i < stats.length; i++) {
                int x = MARGIN + (i % 3) * colW;
                int yy = y + (i / 3) * 80;
                g.setColor(new Color(0xF3F5F8));
                g.fill(new RoundRectangle2D.Double(x, yy, colW - 16, 68, 14, 14));
                g.setFont(Theme.font(16f, Font.PLAIN));
                g.setColor(Theme.textSecondary());
                g.drawString(stats[i][0], x + 16, yy + 26);
                g.setFont(Theme.font(22f, Font.BOLD));
                g.setColor(Theme.text());
                g.drawString(stats[i][1], x + 16, yy + 56);
            }
            y += 180;

            y = heading(g, "How often each symbol appears", y);
            AppState st = new AppState();
            st.setAnalysis(a);
            FrequencyChart chart = new FrequencyChart(st);
            BufferedImage chartImg = paint(chart, contentW, 420);
            g.drawImage(chartImg, MARGIN, y, null);
            y += 440;

            y = heading(g, "How many bits do we need?", y);
            SizeComparisonChart sizes = new SizeComparisonChart(st);
            g.drawImage(paint(sizes, contentW, 150), MARGIN, y, null);
            g.dispose();
            pages.add(page);

            // ---- Page 2: the tree.
            page = newPage();
            g = graphics(page);
            y = heading(g, "The Huffman tree", MARGIN);
            g.setFont(Theme.font(18f, Font.PLAIN));
            g.setColor(Theme.textSecondary());
            g.drawString("Left branch = 0, right branch = 1. A symbol's code is the path from the root to its leaf.", MARGIN, y + 4);
            y += 30;
            BufferedImage treeImg = renderTree(a, treeZoom(a) * 2);    // drawn large, then scaled down: sharper
            Theme.setForceLight(true);
            double scale = Math.min(1.0, Math.min((double) contentW / treeImg.getWidth(),
                    (double) (PAGE_H - y - MARGIN) / treeImg.getHeight()));
            int tw = (int) (treeImg.getWidth() * scale);
            int th = (int) (treeImg.getHeight() * scale);
            g.drawImage(treeImg, MARGIN + (contentW - tw) / 2, y, tw, th, null);
            g.dispose();
            pages.add(page);

            // ---- Page 3+: the code table.
            String[] head = {"Symbol", "Name", "Count", "Share", "Huffman code", "Bits"};
            int[] colX = {0, 110, 400, 530, 650, 960};
            List<Map.Entry<Integer, String>> rows = new ArrayList<>(tree.getCodes().entrySet());
            rows.sort((p, q) -> Long.compare(t.getCount(q.getKey()), t.getCount(p.getKey())));
            int index = 0;
            while (index < rows.size()) {
                page = newPage();
                g = graphics(page);
                y = heading(g, index == 0 ? "Encoding table" : "Encoding table (continued)", MARGIN);
                g.setFont(Theme.font(17f, Font.BOLD));
                g.setColor(Theme.textSecondary());
                for (int c = 0; c < head.length; c++) {
                    g.drawString(head[c], MARGIN + colX[c], y + 6);
                }
                y += 22;
                while (index < rows.size() && y < PAGE_H - MARGIN - 30) {
                    Map.Entry<Integer, String> row = rows.get(index);
                    int s = row.getKey();
                    long count = t.getCount(s);
                    if (index % 2 == 0) {
                        g.setColor(new Color(0xF3F5F8));
                        g.fillRect(MARGIN - 8, y, contentW + 16, 34);
                    }
                    g.setColor(Theme.text());
                    g.setFont(Theme.font(19f, Font.BOLD));
                    g.drawString(Symbols.label(s, a.isBytes()), MARGIN + colX[0], y + 25);
                    g.setFont(Theme.font(16f, Font.PLAIN));
                    g.drawString(shorten(Symbols.describe(s, a.isBytes()), 30), MARGIN + colX[1], y + 24);
                    g.drawString(Format.number(count), MARGIN + colX[2], y + 24);
                    g.drawString(Format.percent(100.0 * count / t.getTotal()), MARGIN + colX[3], y + 24);
                    g.setFont(Theme.mono(18).deriveFont(Font.BOLD));
                    g.drawString(shorten(row.getValue(), 26), MARGIN + colX[4], y + 24);
                    g.setFont(Theme.font(16f, Font.PLAIN));
                    g.drawString(String.valueOf(row.getValue().length()), MARGIN + colX[5], y + 24);
                    y += 34;
                    index++;
                }
                g.dispose();
                pages.add(page);
            }
            return pages;
        } finally {
            Theme.setForceLight(false);
        }
    }

    private static int bar(Graphics2D g, String label, long value, long max, Color color, int y, int contentW) {
        g.setFont(Theme.font(18f, Font.PLAIN));
        g.setColor(Theme.text());
        g.drawString(label, MARGIN, y + 22);
        int area = contentW - 280;
        int w = (int) Math.max(4, (double) value / Math.max(1, max) * area);
        g.setColor(color);
        g.fill(new RoundRectangle2D.Double(MARGIN + 90, y + 4, w, 26, 10, 10));
        g.setColor(Theme.text());
        g.setFont(Theme.font(18f, Font.BOLD));
        g.drawString(Format.bits(value), MARGIN + 100 + w, y + 24);
        return y + 42;
    }

    private static int heading(Graphics2D g, String text, int y) {
        g.setFont(Theme.font(26f, Font.BOLD));
        g.setColor(Theme.text());
        g.drawString(text, MARGIN, y + 24);
        return y + 50;
    }

    private static BufferedImage newPage() {
        BufferedImage img = new BufferedImage(PAGE_W, PAGE_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, PAGE_W, PAGE_H);
        g.dispose();
        return img;
    }

    private static Graphics2D graphics(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        return g;
    }

    private static String shorten(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    /**
     * A tiny PDF writer: every page is one JPEG picture covering an A4 page.
     * (PDF is a text format with numbered objects and a table of their byte offsets at the end.)
     */
    static void writePdf(File file, List<BufferedImage> pages) throws IOException {
        try (OutputStream out = new FileOutputStream(file)) {
            CountingOutput pdf = new CountingOutput(out);
            List<Long> offsets = new ArrayList<>();
            pdf.text("%PDF-1.4\n%âãÏÓ\n");

            int pageCount = pages.size();
            // Object numbers: 1 catalog, 2 page tree, then 3 per page (page, content, image).
            offsets.add(pdf.count);
            pdf.text("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
            StringBuilder kids = new StringBuilder();
            for (int i = 0; i < pageCount; i++) {
                kids.append(3 + 3 * i).append(" 0 R ");
            }
            offsets.add(pdf.count);
            pdf.text("2 0 obj\n<< /Type /Pages /Kids [" + kids + "] /Count " + pageCount + " >>\nendobj\n");

            for (int i = 0; i < pageCount; i++) {
                int pageObj = 3 + 3 * i;
                BufferedImage img = pages.get(i);
                byte[] jpeg = jpeg(img);
                String content = "q 595 0 0 842 0 0 cm /Im0 Do Q\n";

                offsets.add(pdf.count);
                pdf.text(pageObj + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents "
                        + (pageObj + 1) + " 0 R /Resources << /XObject << /Im0 " + (pageObj + 2) + " 0 R >> >> >>\nendobj\n");
                offsets.add(pdf.count);
                pdf.text((pageObj + 1) + " 0 obj\n<< /Length " + content.length() + " >>\nstream\n" + content
                        + "endstream\nendobj\n");
                offsets.add(pdf.count);
                pdf.text((pageObj + 2) + " 0 obj\n<< /Type /XObject /Subtype /Image /Width " + img.getWidth()
                        + " /Height " + img.getHeight() + " /ColorSpace /DeviceRGB /BitsPerComponent 8"
                        + " /Filter /DCTDecode /Length " + jpeg.length + " >>\nstream\n");
                pdf.bytes(jpeg);
                pdf.text("\nendstream\nendobj\n");
            }

            long xref = pdf.count;
            pdf.text("xref\n0 " + (offsets.size() + 1) + "\n0000000000 65535 f \n");
            for (long off : offsets) {
                pdf.text(String.format("%010d 00000 n \n", off));
            }
            pdf.text("trailer\n<< /Size " + (offsets.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF\n");
        }
    }

    private static byte[] jpeg(BufferedImage img) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(0.92f);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (MemoryCacheImageOutputStream ios = new MemoryCacheImageOutputStream(bytes)) {
            writer.setOutput(ios);
            writer.write(null, new IIOImage(img, null, null), param);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }

    private static final class CountingOutput {
        private final OutputStream out;
        private long count;

        CountingOutput(OutputStream out) {
            this.out = out;
        }

        void text(String s) throws IOException {
            bytes(s.getBytes(StandardCharsets.ISO_8859_1));
        }

        void bytes(byte[] b) throws IOException {
            out.write(b);
            count += b.length;
        }
    }

    // ------------------------------------------------------------ dialogs

    private static File chooseFile(Component parent, String name, String extension) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(name));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File f = chooser.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith("." + extension)) {
            f = new File(f.getParentFile(), f.getName() + "." + extension);
        }
        if (f.exists() && JOptionPane.showConfirmDialog(parent, f.getName() + " already exists. Replace it?",
                "Replace file", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return null;
        }
        return f;
    }

    private static void done(Component parent, File f) {
        JOptionPane.showMessageDialog(parent, "Saved " + f.getName() + " (" + Format.bytes(f.length()) + ")",
                "Export", JOptionPane.INFORMATION_MESSAGE);
    }

    private static void fail(Component parent, Exception e) {
        JOptionPane.showMessageDialog(parent, "Could not export:\n" + e.getMessage(), "Export",
                JOptionPane.ERROR_MESSAGE);
    }
}
