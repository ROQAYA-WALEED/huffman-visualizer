package huffman.gui;

import huffman.core.FrequencyTable;
import huffman.core.HuffmanTree;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

/** Tab 1: how often each symbol appears, and what that means for the size. */
public final class FrequencyPanel extends JPanel {

    private final StatTile totalTile = new StatTile("Total symbols");
    private final StatTile uniqueTile = new StatTile("Different symbols");
    private final StatTile entropyTile = new StatTile("Entropy");
    private final StatTile averageTile = new StatTile("Huffman average");
    private final StatTile savedTile = new StatTile("Space saved");

    public FrequencyPanel(AppState state) {
        super(new BorderLayout(0, 12));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));

        entropyTile.setTip("<html>Entropy is the smallest possible average number of bits per symbol.<br>"
                + "No code can do better. Huffman is always within 1 bit of it.</html>");
        averageTile.setTip("Average length of a Huffman code, weighted by how often each symbol appears.");
        savedTile.setTip("<html>Huffman bits compared to the original size.<br>"
                + "A real compressed file also stores the frequency table, so tiny inputs can get bigger.</html>");

        JPanel tiles = new JPanel(new GridLayout(1, 5, 10, 0));
        tiles.setOpaque(false);
        tiles.add(totalTile);
        tiles.add(uniqueTile);
        tiles.add(entropyTile);
        tiles.add(averageTile);
        tiles.add(savedTile);
        add(tiles, BorderLayout.NORTH);

        // Bar chart card.
        FrequencyChart chart = new FrequencyChart(state);
        chart.setName("tour.chart");
        Card chartCard = new Card(new BorderLayout(0, 8));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("How often does each symbol appear?");
        title.setFont(Theme.font(15f, Font.BOLD));
        header.add(title, BorderLayout.WEST);

        JToggleButton byFrequency = new JToggleButton("Most frequent first", true);
        JToggleButton bySymbol = new JToggleButton("A → Z");
        ButtonGroup group = new ButtonGroup();
        group.add(byFrequency);
        group.add(bySymbol);
        byFrequency.addActionListener(e -> chart.setSort(FrequencyChart.Sort.BY_FREQUENCY));
        bySymbol.addActionListener(e -> chart.setSort(FrequencyChart.Sort.BY_SYMBOL));
        JPanel sortButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        sortButtons.setOpaque(false);
        sortButtons.add(byFrequency);
        sortButtons.add(bySymbol);
        header.add(sortButtons, BorderLayout.EAST);

        JLabel hint = new JLabel("Frequent symbols will get short codes, rare ones long codes. "
                + "Click a bar to follow that symbol in every tab.");
        Theme.secondary(hint);
        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.setOpaque(false);
        top.add(header, BorderLayout.NORTH);
        top.add(hint, BorderLayout.SOUTH);
        chartCard.add(top, BorderLayout.NORTH);

        JScrollPane scroll = new PlainScroll(chart);
        chartCard.add(scroll, BorderLayout.CENTER);
        add(chartCard, BorderLayout.CENTER);

        // Size comparison card.
        Card sizeCard = new Card(new BorderLayout(0, 8));
        JLabel sizeTitle = new JLabel("How many bits do we need?");
        sizeTitle.setFont(Theme.font(15f, Font.BOLD));
        sizeCard.add(sizeTitle, BorderLayout.NORTH);
        ((BorderLayout) sizeCard.getLayout()).setHgap(28);
        sizeCard.add(new SizeComparisonChart(state), BorderLayout.CENTER);
        SavingsView savings = new SavingsView(state);
        savings.setName("tour.savings");
        sizeCard.add(savings, BorderLayout.WEST);
        add(sizeCard, BorderLayout.SOUTH);

        state.onAnalysis(this::updateTiles);
        updateTiles(state.getAnalysis());
    }

    private void updateTiles(Analysis a) {
        FrequencyTable t = a.table();
        HuffmanTree tree = a.tree();
        if (a.isEmpty()) {
            for (StatTile tile : new StatTile[] {totalTile, uniqueTile, entropyTile, averageTile, savedTile}) {
                tile.set("–", "");
            }
            return;
        }
        totalTile.setNumber(t.getTotal(), v -> Format.number(Math.round(v)), a.unit() + "s");
        uniqueTile.setNumber(t.getDistinct(), v -> Format.number(Math.round(v)), "= leaves in the tree");
        entropyTile.setNumber(t.entropy(), v -> Format.decimal(v, 3), "bits per symbol (the limit)");
        averageTile.setNumber(tree.averageCodeLength(), v -> Format.decimal(v, 3), "bits per symbol");
        double saved = 100.0 * (t.originalBits() - tree.encodedBits()) / t.originalBits();
        savedTile.setNumber(saved, Format::percent,
                Format.number(t.originalBits()) + " → " + Format.number(tree.encodedBits()) + " bits");
    }
}
