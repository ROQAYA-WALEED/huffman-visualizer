package huffman.gui;

import huffman.core.FrequencyTable;
import huffman.core.HuffmanTree;
import huffman.core.Symbols;
import huffman.core.TextCodec;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Tab 3: the code of every symbol, and the text written with those codes. */
public final class EncodingPanel extends JPanel {

    private static final int MAX_BITS_SHOWN = 20_000;

    private final AppState state;
    private final CodeTableModel model = new CodeTableModel();
    private final JTable table = new JTable(model);
    private final JLabel summary = new JLabel(" ");
    private final JLabel check = new JLabel(" ");
    private final JTextArea bitsArea = new JTextArea(3, 40);
    private final JButton copyButton = new JButton("Copy bits");
    private String fullBits = "";
    private boolean syncing;
    private boolean decodedOk = true;

    @Override
    public void updateUI() {
        super.updateUI();
        if (check != null) {
            check.setForeground(decodedOk ? Theme.good() : Theme.bad());
        }
    }

    public EncodingPanel(AppState state) {
        super(new BorderLayout(0, 12));
        this.state = state;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));

        // --- Table card.
        Card tableCard = new Card(new BorderLayout(0, 8));
        tableCard.setName("tour.table");
        JLabel title = new JLabel("Encoding table");
        title.setFont(Theme.font(15f, Font.BOLD));
        JLabel hint = new JLabel("Click a column title to sort. Click a row to highlight that symbol everywhere.");
        Theme.secondary(hint);
        JPanel head = new JPanel(new BorderLayout(0, 4));
        head.setOpaque(false);
        head.add(title, BorderLayout.NORTH);
        head.add(hint, BorderLayout.SOUTH);
        tableCard.add(head, BorderLayout.NORTH);

        table.setRowSorter(new TableRowSorter<>(model));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(Object.class, new CellRenderer());
        table.setDefaultRenderer(Long.class, new CellRenderer());
        table.setDefaultRenderer(Integer.class, new CellRenderer());
        table.setDefaultRenderer(Double.class, new CellRenderer());
        int[] widths = {70, 120, 70, 70, 170, 170, 70, 110, 110};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || syncing) {
                return;
            }
            int row = table.getSelectedRow();
            state.setSelected(row < 0 ? null : model.symbolAt(table.convertRowIndexToModel(row)));
        });
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        tableCard.add(summary, BorderLayout.SOUTH);

        // --- Encoded message card.
        Card messageCard = new Card(new BorderLayout(0, 8));
        JLabel messageTitle = new JLabel("Your text, written in Huffman code");
        messageTitle.setFont(Theme.font(15f, Font.BOLD));
        messageCard.add(messageTitle, BorderLayout.NORTH);
        EncodedMessageView view = new EncodedMessageView(state);
        JScrollPane viewScroll = new PlainScroll(view);

        bitsArea.setEditable(false);
        bitsArea.setLineWrap(true);
        bitsArea.setFont(Theme.mono(13));
        copyButton.addActionListener(e -> Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(fullBits), null));
        JPanel bitsPanel = new JPanel(new BorderLayout(0, 6));
        bitsPanel.setOpaque(false);
        JPanel bitsHead = new JPanel(new BorderLayout());
        bitsHead.setOpaque(false);
        JLabel bitsTitle = new JLabel("All the bits together (this is what gets saved):");
        bitsHead.add(bitsTitle, BorderLayout.WEST);
        JPanel bitsButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        bitsButtons.setOpaque(false);
        bitsButtons.add(check);
        bitsButtons.add(copyButton);
        bitsHead.add(bitsButtons, BorderLayout.EAST);
        bitsPanel.add(bitsHead, BorderLayout.NORTH);
        bitsPanel.add(new JScrollPane(bitsArea), BorderLayout.CENTER);

        JSplitPane inner = new JSplitPane(JSplitPane.VERTICAL_SPLIT, viewScroll, bitsPanel);
        inner.setResizeWeight(0.65);
        inner.setBorder(null);
        inner.setOpaque(false);
        messageCard.add(inner, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableCard, messageCard);
        split.setResizeWeight(0.5);
        split.setBorder(null);
        split.setOpaque(false);
        split.setDividerSize(12);
        add(split, BorderLayout.CENTER);

        state.onAnalysis(this::reload);
        state.onSelection(this::selectRow);
        reload(state.getAnalysis());
    }

    private void reload(Analysis a) {
        model.load(a);
        FrequencyTable t = a.table();
        HuffmanTree tree = a.tree();
        if (a.isEmpty()) {
            summary.setText(" ");
            check.setText(" ");
            bitsArea.setText("");
            fullBits = "";
            copyButton.setEnabled(false);
            return;
        }
        summary.setText("<html>Total: <b>" + Format.number(tree.encodedBits()) + " bits</b> with Huffman instead of "
                + Format.number(t.originalBits()) + " bits. Average code length "
                + Format.decimal(tree.averageCodeLength(), 2) + " bits. No code is the start of another code "
                + "(prefix-free), so the bits can be decoded without separators.</html>");
        if (a.text() == null) {
            fullBits = "";
            bitsArea.setText("(Bit view is available for typed text.)");
            check.setText(" ");
            copyButton.setEnabled(false);
            return;
        }
        fullBits = TextCodec.encode(a.text(), tree);
        boolean ok = TextCodec.decode(fullBits, tree).equals(a.text());
        decodedOk = ok;
        check.setForeground(ok ? Theme.good() : Theme.bad());
        check.setText(ok ? "✓ Decoding these bits gives back your text" : "✗ Decoding failed");
        bitsArea.setText(fullBits.length() > MAX_BITS_SHOWN
                ? fullBits.substring(0, MAX_BITS_SHOWN) + " … (" + Format.number(fullBits.length()) + " bits in total)"
                : fullBits);
        bitsArea.setCaretPosition(0);
        copyButton.setEnabled(true);
    }

    private void selectRow(Integer symbol) {
        syncing = true;
        try {
            int modelRow = symbol == null ? -1 : model.rowOf(symbol);
            if (modelRow < 0) {
                table.clearSelection();
            } else {
                int viewRow = table.convertRowIndexToView(modelRow);
                table.setRowSelectionInterval(viewRow, viewRow);
                table.scrollRectToVisible(table.getCellRect(viewRow, 0, true));
            }
        } finally {
            syncing = false;
        }
    }

    /** One row per symbol. */
    private static final class CodeTableModel extends AbstractTableModel {
        private final String[] columns = {"Symbol", "Name", "Count", "Share", "Original bits",
            "Huffman code", "Length", "Bits before", "Bits after"};
        private final List<Object[]> rows = new ArrayList<>();
        private final List<Integer> symbols = new ArrayList<>();

        void load(Analysis a) {
            rows.clear();
            symbols.clear();
            FrequencyTable t = a.table();
            boolean bytes = a.isBytes();
            for (Map.Entry<Integer, String> e : a.tree().getCodes().entrySet()) {
                int s = e.getKey();
                long count = t.getCount(s);
                String code = e.getValue();
                int originalLength = Symbols.originalBitLength(s, bytes);
                symbols.add(s);
                rows.add(new Object[] {
                    Symbols.label(s, bytes),
                    Symbols.describe(s, bytes),
                    count,
                    100.0 * count / t.getTotal(),
                    Symbols.originalBinary(s, bytes),
                    code,
                    code.length(),
                    count * originalLength,
                    count * code.length()
                });
            }
            fireTableDataChanged();
        }

        int symbolAt(int row) {
            return symbols.get(row);
        }

        int rowOf(int symbol) {
            return symbols.indexOf(symbol);
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Class<?> getColumnClass(int column) {
            switch (column) {
                case 2: case 7: case 8: return Long.class;
                case 3: return Double.class;
                case 6: return Integer.class;
                default: return String.class;
            }
        }

        @Override
        public Object getValueAt(int row, int column) {
            return rows.get(row)[column];
        }
    }

    /** Monospace for bits, bold for the Huffman code, numbers aligned right. */
    private static final class CellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Object shown = value instanceof Double d ? Format.percent(d)
                    : value instanceof Long l ? Format.number(l) : value;
            super.getTableCellRendererComponent(table, shown, isSelected, false, row, column);
            int modelColumn = table.convertColumnIndexToModel(column);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            if (modelColumn == 4) {
                setFont(Theme.mono(13));
            } else if (modelColumn == 5) {
                setFont(Theme.mono(14).deriveFont(Font.BOLD));
            } else if (modelColumn == 0) {
                setFont(Theme.font(15f, Font.BOLD));
            } else {
                setFont(table.getFont());
            }
            setHorizontalAlignment(value instanceof Number ? SwingConstants.RIGHT
                    : modelColumn == 0 ? SwingConstants.CENTER : SwingConstants.LEFT);
            if (!isSelected) {
                setForeground(modelColumn == 1 || modelColumn == 4 ? Theme.textSecondary() : Theme.text());
            }
            return this;
        }
    }
}
