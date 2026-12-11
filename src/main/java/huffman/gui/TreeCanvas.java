package huffman.gui;

import huffman.core.HuffmanNode;
import huffman.core.HuffmanTree;
import huffman.core.Symbols;

import javax.swing.JComponent;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.ToolTipManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws the Huffman tree and animates how it is built, one merge at a time.
 *
 * <p>"Step k" means k merges are done. At step k the priority queue holds a forest of
 * small trees, drawn left to right from smallest to largest frequency. Going to step k+1,
 * the two smallest trees glow, then slide under their new parent, and the forest re-sorts.
 *
 * <p>When the tree is complete, clicking a leaf (or selecting a symbol anywhere) lights up
 * the path from the root to that leaf: the 0s and 1s along the path are its code.
 */
public final class TreeCanvas extends JComponent implements Scrollable {

    private static final double LEAF_GAP = 50;      // horizontal space per leaf
    private static final double TREE_GAP = 0.35;    // extra space between trees of the forest (in leaves)
    private static final double LEVEL_GAP = 72;     // vertical space per level
    private static final double MARGIN = 36;
    private static final double R = 19;             // node radius

    private static final double HIGHLIGHT_PART = 0.3;   // first 30% of a step: the two nodes glow

    private final AppState state;
    private final Animator stepAnimator = new Animator();
    private final Animator pathAnimator = new Animator();
    private final List<Runnable> listeners = new ArrayList<>();

    private HuffmanTree tree;
    private int step;                 // merges done
    private boolean animating;
    private double progress;          // 0..1 while animating from step to step + 1
    private boolean playing;
    private double speed = 1;
    private double zoom = 1;
    private double pathProgress = 1;
    private Timer pauseTimer;

    // Decode animation: bits walk down the tree until they reach a letter.
    private final Animator decodeAnimator = new Animator();
    private boolean decoding;
    private String decodeBits = "";
    private int decodeIndex;                       // next bit to read
    private final List<HuffmanNode> decodePath = new ArrayList<>();
    private HuffmanNode decodeTarget;              // child the dot is moving to
    private double decodeT;                        // 0..1 along the current branch
    private HuffmanNode decodeFlash;               // leaf just reached
    private final StringBuilder decoded = new StringBuilder();
    private HuffmanNode hoverNode;

    private final Map<Integer, Map<HuffmanNode, Point2D>> layoutCache = new HashMap<>();
    private final Map<HuffmanNode, HuffmanNode> parentOf = new IdentityHashMap<>();
    private final Map<HuffmanNode, String> contents = new IdentityHashMap<>();
    private double contentWidth;
    private double contentHeight;

    public TreeCanvas(AppState state) {
        this.state = state;
        setFocusable(true);
        ToolTipManager.sharedInstance().registerComponent(this);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                HuffmanNode node = nodeAt(e.getX(), e.getY());
                if (node != null && node.isLeaf()) {
                    Integer symbol = node.getSymbol();
                    state.setSelected(symbol.equals(state.getSelected()) ? null : symbol);
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                HuffmanNode node = nodeAt(e.getX(), e.getY());
                if (node != hoverNode) {
                    hoverNode = node;
                    repaint();
                }
                setCursor(java.awt.Cursor.getPredefinedCursor(node != null && node.isLeaf()
                        ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(e -> {
            if (e.isControlDown() || e.isMetaDown()) {
                setZoom(zoom * (e.getWheelRotation() < 0 ? 1.1 : 1 / 1.1));
            } else if (getParent() != null && getParent().getParent() != null) {
                getParent().getParent().dispatchEvent(e);      // normal scrolling
            }
        });
        state.onAnalysis(a -> load(a.tree()));
        state.onSelection(s -> {
            if (isComplete() && s != null) {
                pathAnimator.start(Math.max(400, 220L * pathLength(s)), t -> {
                    pathProgress = t;
                    repaint();
                }, null);
            } else {
                pathProgress = 1;
                repaint();
            }
        });
        load(state.getAnalysis().tree());
    }

    // ------------------------------------------------------------ public API

    public void onChange(Runnable listener) {
        listeners.add(listener);
    }

    public HuffmanTree getTree() {
        return tree;
    }

    public int getStep() {
        return step;
    }

    public int getStepCount() {
        return tree == null ? 0 : tree.getSteps().size();
    }

    public boolean isComplete() {
        return tree != null && !tree.isEmpty() && step == getStepCount() && !animating;
    }

    public boolean isAnimating() {
        return animating;
    }

    public boolean isPlaying() {
        return playing;
    }

    /** The queue (forest) as it is now, smallest first. */
    public List<HuffmanNode> currentQueue() {
        return forest(step);
    }

    /** The merge that will happen next, or null when the tree is complete. */
    public HuffmanTree.BuildStep nextStep() {
        return step < getStepCount() ? tree.getSteps().get(step) : null;
    }

    /** The leaf symbols inside a subtree, e.g. "a, b, c". */
    public String contentsOf(HuffmanNode node) {
        return contents.computeIfAbsent(node, n -> {
            List<String> labels = new ArrayList<>();
            collectLeaves(n, labels);
            String joined = String.join(", ", labels);
            return joined.length() > 28 ? joined.substring(0, 26) + "…" : joined;
        });
    }

    public void setSpeed(double speed) {
        this.speed = speed;
    }

    public void play() {
        stopDecode();
        if (tree == null || tree.isEmpty()) {
            return;
        }
        if (step == getStepCount() && !animating) {
            jumpTo(0);
        }
        playing = true;
        if (!animating) {
            animateNext();
        }
        fire();
    }

    public void pause() {
        playing = false;
        if (pauseTimer != null) {
            pauseTimer.stop();
        }
        fire();
    }

    public void next() {
        stopDecode();
        pause();
        if (animating) {
            finishAnimation();
        } else {
            animateNext();
        }
    }

    public void back() {
        stopDecode();
        pause();
        if (animating) {
            finishAnimation();
            jumpTo(step - 1);
        } else {
            jumpTo(step - 1);
        }
    }

    public void reset() {
        stopDecode();
        pause();
        jumpTo(0);
    }

    public void finish() {
        stopDecode();
        pause();
        jumpTo(getStepCount());
    }

    // ------------------------------------------------------------ decode animation

    public boolean isDecoding() {
        return decoding;
    }

    /** The bits being decoded, how many are read, and the text decoded so far. */
    public String getDecodeBits() {
        return decodeBits;
    }

    public int getDecodeIndex() {
        return decodeIndex;
    }

    public String getDecoded() {
        return decoded.toString();
    }

    /** Starts walking the given bits down the finished tree. */
    public void startDecode(String bits) {
        if (tree == null || tree.isEmpty() || bits.isEmpty()) {
            return;
        }
        pause();
        jumpTo(getStepCount());
        state.setSelected(null);
        decoding = true;
        decodeBits = bits;
        decodeIndex = 0;
        decoded.setLength(0);
        decodePath.clear();
        decodePath.add(tree.getRoot());
        decodeFlash = null;
        fire();
        decodeNextBit();
    }

    public void stopDecode() {
        decodeAnimator.stop();
        if (decoding) {
            decoding = false;
            decodeTarget = null;
            decodeFlash = null;
            repaint();
            fire();
        }
    }

    private void decodeNextBit() {
        if (!decoding) {
            return;
        }
        if (decodeIndex >= decodeBits.length()) {
            decodeTarget = null;      // finished: keep showing the result until the user leaves decode mode
            repaint();
            fire();
            return;
        }
        HuffmanNode node = decodePath.get(decodePath.size() - 1);
        char bit = decodeBits.charAt(decodeIndex);
        if (node.isLeaf()) {           // single-symbol tree: every bit is the one symbol
            decodeIndex++;
            reachLeaf(node);
            return;
        }
        decodeTarget = bit == '0' ? node.getLeft() : node.getRight();
        decodeAnimator.start(Math.round(650 / speed), t -> {
            decodeT = Animator.easeInOut(t);
            repaint();
        }, () -> {
            decodeIndex++;
            decodePath.add(decodeTarget);
            HuffmanNode reached = decodeTarget;
            decodeTarget = null;
            fire();
            if (reached.isLeaf()) {
                reachLeaf(reached);
            } else {
                decodeNextBit();
            }
        });
    }

    /** A letter is found: show it, then jump back to the root. */
    private void reachLeaf(HuffmanNode leaf) {
        decoded.appendCodePoint(leaf.getSymbol());
        decodeFlash = leaf;
        fire();
        decodeAnimator.start(Math.round(700 / speed), t -> repaint(), () -> {
            decodeFlash = null;
            decodePath.clear();
            decodePath.add(tree.getRoot());
            decodeNextBit();
        });
    }

    public double getZoom() {
        return zoom;
    }

    public void setZoom(double z) {
        zoom = Math.max(0.15, Math.min(2.5, z));
        revalidate();
        repaint();
        fire();
    }

    /** Zooms so the whole tree fits in the visible area (at most 150%). */
    public void zoomToFit() {
        if (!(getParent() instanceof JViewport viewport) || contentWidth == 0) {
            return;
        }
        double w = viewport.getWidth() / contentWidth;
        double h = viewport.getHeight() / contentHeight;
        double z = Math.min(1.5, Math.min(w, h));
        if (z < 0.4) {
            // A very wide tree (many symbols): fit the height and scroll sideways instead.
            z = Math.max(0.4, Math.min(1.0, h));
        }
        setZoom(z);
        // Show the middle of the tree, where the root is.
        javax.swing.SwingUtilities.invokeLater(() -> {
            int x = (int) Math.max(0, (getPreferredSize().width - viewport.getWidth()) / 2.0);
            viewport.setViewPosition(new java.awt.Point(x, 0));
        });
    }

    // ------------------------------------------------------------ playback

    private void load(HuffmanTree newTree) {
        stopDecode();
        stepAnimator.stop();
        pathAnimator.stop();
        if (pauseTimer != null) {
            pauseTimer.stop();
        }
        tree = newTree;
        playing = false;
        animating = false;
        step = 0;
        pathProgress = 1;
        layoutCache.clear();
        parentOf.clear();
        contents.clear();
        if (tree.getRoot() != null) {
            indexParents(tree.getRoot());
        }
        computeContentSize();
        revalidate();
        repaint();
        javax.swing.SwingUtilities.invokeLater(this::zoomToFit);
        fire();
    }

    private void jumpTo(int newStep) {
        stepAnimator.stop();
        animating = false;
        step = Math.max(0, Math.min(getStepCount(), newStep));
        repaint();
        fire();
    }

    private void animateNext() {
        if (step >= getStepCount()) {
            playing = false;
            fire();
            return;
        }
        animating = true;
        fire();
        stepAnimator.start(Math.round(1400 / speed), t -> {
            progress = t;
            repaint();
        }, () -> {
            animating = false;
            step++;
            repaint();
            fire();
            if (playing) {
                if (step < getStepCount()) {
                    pauseTimer = new Timer((int) Math.round(450 / speed), e -> {
                        if (playing) {
                            animateNext();
                        }
                    });
                    pauseTimer.setRepeats(false);
                    pauseTimer.start();
                } else {
                    playing = false;
                    fire();
                }
            }
        });
    }

    private void finishAnimation() {
        stepAnimator.stop();
        animating = false;
        step++;
        repaint();
        fire();
    }

    private void fire() {
        listeners.forEach(Runnable::run);
    }

    // ------------------------------------------------------------ layout

    /** Trees in the queue after k merges, smallest first. */
    private List<HuffmanNode> forest(int k) {
        if (tree == null || tree.isEmpty()) {
            return Collections.emptyList();
        }
        if (k < getStepCount()) {
            return tree.getSteps().get(k).getQueueBefore();
        }
        return List.of(tree.getRoot());
    }

    /** Node positions (in pixels, before zoom) for step k. */
    private Map<HuffmanNode, Point2D> layout(int k) {
        return layoutCache.computeIfAbsent(k, key -> {
            Map<HuffmanNode, Point2D> positions = new LinkedHashMap<>();
            double[] nextLeafSlot = {0};
            boolean first = true;
            for (HuffmanNode root : forest(key)) {
                if (!first) {
                    nextLeafSlot[0] += TREE_GAP;
                }
                first = false;
                place(root, 0, nextLeafSlot, positions);
            }
            // Center the forest inside the (fixed) content width.
            double used = nextLeafSlot[0] - 1;
            double shift = (contentWidth - 2 * MARGIN - used * LEAF_GAP) / 2;
            for (Point2D p : positions.values()) {
                p.setLocation(p.getX() + shift, p.getY());
            }
            return positions;
        });
    }

    /** In-order placement: leaves get the next free slot, parents sit above the middle of their children. */
    private double place(HuffmanNode node, int depth, double[] nextLeafSlot, Map<HuffmanNode, Point2D> out) {
        double x;
        if (node.isLeaf()) {
            x = MARGIN + nextLeafSlot[0] * LEAF_GAP;
            nextLeafSlot[0] += 1;
        } else {
            double left = place(node.getLeft(), depth + 1, nextLeafSlot, out);
            double right = place(node.getRight(), depth + 1, nextLeafSlot, out);
            x = (left + right) / 2;
        }
        out.put(node, new Point2D.Double(x, MARGIN + depth * LEVEL_GAP));
        return x;
    }

    private void computeContentSize() {
        if (tree == null || tree.isEmpty()) {
            contentWidth = 0;
            contentHeight = 0;
            return;
        }
        int leaves = tree.getLeaves().size();
        double forestSlots = leaves + TREE_GAP * (leaves - 1);
        contentWidth = 2 * MARGIN + (forestSlots - 1) * LEAF_GAP + 40;
        contentHeight = 2 * MARGIN + tree.height() * LEVEL_GAP + 70;   // room for labels and the code bubble
    }

    private void indexParents(HuffmanNode node) {
        if (!node.isLeaf()) {
            parentOf.put(node.getLeft(), node);
            parentOf.put(node.getRight(), node);
            indexParents(node.getLeft());
            indexParents(node.getRight());
        }
    }

    private void collectLeaves(HuffmanNode node, List<String> out) {
        if (node.isLeaf()) {
            out.add(Symbols.label(node.getSymbol(), tree.getFrequencies().isBytes()));
        } else {
            collectLeaves(node.getLeft(), out);
            collectLeaves(node.getRight(), out);
        }
    }

    private HuffmanNode leafOf(int symbol) {
        for (HuffmanNode leaf : tree.getLeaves()) {
            if (leaf.getSymbol() == symbol) {
                return leaf;
            }
        }
        return null;
    }

    private int pathLength(int symbol) {
        return tree.getCodes().containsKey(symbol) ? tree.getCode(symbol).length() : 0;
    }

    /** Current positions, taking a running animation into account. */
    private Map<HuffmanNode, Point2D> currentPositions() {
        if (!animating) {
            return layout(step);
        }
        Map<HuffmanNode, Point2D> from = layout(step);
        Map<HuffmanNode, Point2D> to = layout(step + 1);
        double move = moveProgress();
        Map<HuffmanNode, Point2D> result = new IdentityHashMap<>();
        for (Map.Entry<HuffmanNode, Point2D> e : to.entrySet()) {
            Point2D end = e.getValue();
            Point2D start = from.getOrDefault(e.getKey(), end);
            result.put(e.getKey(), new Point2D.Double(
                    start.getX() + (end.getX() - start.getX()) * move,
                    start.getY() + (end.getY() - start.getY()) * move));
        }
        return result;
    }

    private double moveProgress() {
        if (!animating || progress < HIGHLIGHT_PART) {
            return 0;
        }
        return Animator.easeInOut((progress - HIGHLIGHT_PART) / (1 - HIGHLIGHT_PART));
    }

    private double offsetX() {
        double scaled = contentWidth * zoom;
        return scaled < getWidth() ? (getWidth() - scaled) / 2 / zoom : 0;
    }

    private HuffmanNode nodeAt(int mx, int my) {
        if (tree == null || tree.isEmpty()) {
            return null;
        }
        double x = mx / zoom - offsetX();
        double y = my / zoom;
        for (Map.Entry<HuffmanNode, Point2D> e : currentPositions().entrySet()) {
            if (e.getValue().distance(x, y) <= R + 4) {
                return e.getKey();
            }
        }
        return null;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        HuffmanNode node = nodeAt(e.getX(), e.getY());
        if (node == null) {
            return null;
        }
        boolean bytes = tree.getFrequencies().isBytes();
        if (node.isLeaf()) {
            String code = isComplete() ? "<br>Code: <b><code>" + tree.getCode(node.getSymbol()) + "</code></b>" : "";
            return "<html><b>" + FrequencyChart.escape(Symbols.label(node.getSymbol(), bytes)) + "</b> ("
                    + Symbols.describe(node.getSymbol(), bytes) + ")<br>Leaf, frequency "
                    + Format.number(node.getFrequency()) + code + "</html>";
        }
        return "<html>Internal node: " + Format.number(node.getLeft().getFrequency()) + " + "
                + Format.number(node.getRight().getFrequency()) + " = <b>" + Format.number(node.getFrequency())
                + "</b><br>Contains: " + FrequencyChart.escape(contentsOf(node)) + "</html>";
    }

    // ------------------------------------------------------------ painting

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        if (tree == null || tree.isEmpty()) {
            g2.setColor(Theme.textSecondary());
            g2.setFont(Theme.font(14f, Font.PLAIN));
            String msg = "Type some text above, then press ▶ Play to watch the tree grow.";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2, getHeight() / 2);
            g2.dispose();
            return;
        }
        g2.scale(zoom, zoom);
        g2.translate(offsetX(), 0);

        Map<HuffmanNode, Point2D> pos = currentPositions();
        HuffmanTree.BuildStep current = step < getStepCount() ? tree.getSteps().get(step) : null;
        HuffmanNode newParent = animating && current != null ? current.getParent() : null;
        double move = moveProgress();
        double parentAlpha = newParent == null ? 1 : move;

        // Path to the selected symbol (only on the complete tree).
        List<HuffmanNode> path = new ArrayList<>();
        Integer selected = state.getSelected();
        double litEdges;
        Point2D[] dotEdge = null;          // the branch the travelling bit is on
        double dotT = 0;
        String dotBit = null;
        if (decoding) {
            path.addAll(decodePath);
            litEdges = path.size() - 1;
            if (decodeTarget != null) {
                dotEdge = new Point2D[] {pos.get(path.get(path.size() - 1)), pos.get(decodeTarget)};
                dotT = decodeT;
                dotBit = String.valueOf(decodeBits.charAt(decodeIndex));
            }
        } else {
            if (isComplete() && selected != null) {
                HuffmanNode leaf = leafOf(selected);
                for (HuffmanNode n = leaf; n != null; n = parentOf.get(n)) {
                    path.add(0, n);
                }
            }
            litEdges = path.size() <= 1 ? 0 : pathProgress * (path.size() - 1);
            if (path.size() > 1 && pathProgress < 1) {
                int i = Math.min(path.size() - 2, (int) Math.floor(litEdges));
                dotEdge = new Point2D[] {pos.get(path.get(i)), pos.get(path.get(i + 1))};
                dotT = litEdges - i;
                dotBit = path.get(i + 1) == path.get(i).getLeft() ? "0" : "1";
            }
        }

        // Edges.
        for (Map.Entry<HuffmanNode, Point2D> e : pos.entrySet()) {
            HuffmanNode node = e.getKey();
            if (node.isLeaf()) {
                continue;
            }
            float alpha = node == newParent ? (float) parentAlpha : 1f;
            drawEdge(g2, e.getValue(), pos.get(node.getLeft()), "0", alpha, edgeLight(path, node, node.getLeft(), litEdges));
            drawEdge(g2, e.getValue(), pos.get(node.getRight()), "1", alpha, edgeLight(path, node, node.getRight(), litEdges));
        }

        // Nodes.
        double pulse = animating && progress < HIGHLIGHT_PART + 0.2 ? Math.sin(progress / (HIGHLIGHT_PART + 0.2) * Math.PI) : 0;
        for (Map.Entry<HuffmanNode, Point2D> e : pos.entrySet()) {
            HuffmanNode node = e.getKey();
            boolean merging = current != null && (node == current.getLeft() || node == current.getRight());
            int pathIndex = path.indexOf(node);
            boolean onPath = pathIndex >= 0 && pathIndex <= litEdges + 1e-9;
            if (node == newParent) {
                double scale = Animator.easeOutBack(Math.min(1, move));
                drawNode(g2, node, e.getValue(), scale, (float) parentAlpha, NodeMark.FRESH, 0);
            } else {
                NodeMark mark = node == decodeFlash ? NodeMark.MERGING
                        : onPath ? NodeMark.PATH
                        : merging && (animating || !playing) ? (animating ? NodeMark.MERGING : NodeMark.NEXT)
                        : NodeMark.NONE;
                double grow = node == hoverNode && !animating ? 1.12 : 1;
                drawNode(g2, node, e.getValue(), grow, 1f, mark, merging && animating ? pulse
                        : node == decodeFlash ? 0.8 : 0);
            }
        }

        // The travelling bit.
        if (dotEdge != null && dotEdge[0] != null && dotEdge[1] != null) {
            Point2D d = curvePoint(dotEdge[0], dotEdge[1], dotT);
            double rr = 11;
            g2.setColor(Theme.withAlpha(Theme.accent(), 0.3f));
            g2.fill(new Ellipse2D.Double(d.getX() - rr - 5, d.getY() - rr - 5, 2 * rr + 10, 2 * rr + 10));
            g2.setColor(Theme.accent());
            g2.fill(new Ellipse2D.Double(d.getX() - rr, d.getY() - rr, 2 * rr, 2 * rr));
            g2.setFont(Theme.mono(14).deriveFont(Font.BOLD));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(Theme.onFill());
            g2.drawString(dotBit, (float) (d.getX() - fm.stringWidth(dotBit) / 2.0),
                    (float) (d.getY() + (fm.getAscent() - fm.getDescent()) / 2.0));
        }

        // Decode: the letter that was just found.
        if (decoding && decodeFlash != null) {
            drawCodeBubble(g2, pos.get(decodeFlash), "found " + Symbols.label(decodeFlash.getSymbol(), tree.getFrequencies().isBytes()));
        }

        // The code bubble under the selected leaf.
        if (!decoding && !path.isEmpty() && pathProgress >= 1) {
            HuffmanNode leaf = path.get(path.size() - 1);
            drawCodeBubble(g2, pos.get(leaf), tree.getCode(leaf.getSymbol()));
        }
        g2.dispose();
    }

    private static boolean edgeLight(List<HuffmanNode> path, HuffmanNode parent, HuffmanNode child, double litEdges) {
        int i = path.indexOf(parent);
        return i >= 0 && i + 1 < path.size() && path.get(i + 1) == child && i < litEdges;
    }

    /** A smooth S-shaped branch from the bottom of the parent to the top of the child. */
    private static java.awt.geom.CubicCurve2D curve(Point2D from, Point2D to) {
        double x1 = from.getX();
        double y1 = from.getY() + R;
        double x2 = to.getX();
        double y2 = to.getY() - R;
        double midY = (y1 + y2) / 2;
        return new java.awt.geom.CubicCurve2D.Double(x1, y1, x1, midY, x2, midY, x2, y2);
    }

    /** Point at t (0..1) along the branch, used by the travelling bit. */
    private static Point2D curvePoint(Point2D from, Point2D to, double t) {
        java.awt.geom.CubicCurve2D c = curve(from, to);
        double u = 1 - t;
        double x = u * u * u * c.getX1() + 3 * u * u * t * c.getCtrlX1() + 3 * u * t * t * c.getCtrlX2() + t * t * t * c.getX2();
        double y = u * u * u * c.getY1() + 3 * u * u * t * c.getCtrlY1() + 3 * u * t * t * c.getCtrlY2() + t * t * t * c.getY2();
        return new Point2D.Double(x, y);
    }

    private void drawEdge(Graphics2D g2, Point2D from, Point2D to, String bit, float alpha, boolean lit) {
        if (from == null || to == null) {
            return;
        }
        Color line = lit ? Theme.accent() : Theme.mix(Theme.surface(), Theme.textSecondary(), 0.7f);
        g2.setColor(Theme.withAlpha(line, alpha));
        Stroke old = g2.getStroke();
        g2.setStroke(new BasicStroke(lit ? 3.5f : 2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(curve(from, to));
        g2.setStroke(old);

        // The bit sits on the middle of the branch, in a small round label.
        Point2D mid = curvePoint(from, to, 0.5);
        g2.setFont(Theme.font(lit ? 13f : 11.5f, Font.BOLD));
        FontMetrics fm = g2.getFontMetrics();
        double r = lit ? 10 : 8.5;
        g2.setColor(Theme.withAlpha(lit ? Theme.accent() : Theme.mix(Theme.surface(), Theme.textSecondary(), 0.25f), alpha));
        g2.fill(new Ellipse2D.Double(mid.getX() - r, mid.getY() - r, 2 * r, 2 * r));
        g2.setColor(Theme.withAlpha(lit ? Theme.onFill() : Theme.text(), alpha));
        g2.drawString(bit, (float) (mid.getX() - fm.stringWidth(bit) / 2.0),
                (float) (mid.getY() + (fm.getAscent() - fm.getDescent()) / 2.0));
    }

    private enum NodeMark { NONE, NEXT, MERGING, FRESH, PATH }

    private void drawNode(Graphics2D g2, HuffmanNode node, Point2D p, double scale, float alpha, NodeMark mark, double pulse) {
        double r = R * scale;
        if (r <= 0.5) {
            return;
        }
        boolean bytes = tree.getFrequencies().isBytes();
        Ellipse2D circle = new Ellipse2D.Double(p.getX() - r, p.getY() - r, 2 * r, 2 * r);

        // Glow ring.
        if (mark == NodeMark.MERGING || mark == NodeMark.PATH || mark == NodeMark.FRESH) {
            Color ringColor = mark == NodeMark.FRESH ? Theme.fresh() : Theme.accent();
            double ring = r + 5 + pulse * 7;
            g2.setColor(Theme.withAlpha(ringColor, alpha * (float) (0.28 + 0.3 * pulse)));
            g2.fill(new Ellipse2D.Double(p.getX() - ring, p.getY() - ring, 2 * ring, 2 * ring));
        }

        Color fill;
        Color label;
        if (mark == NodeMark.FRESH) {
            fill = Theme.fresh();
            label = Theme.onFill();
        } else if (mark == NodeMark.MERGING || mark == NodeMark.PATH && node.isLeaf()) {
            fill = Theme.accent();
            label = Theme.onFill();
        } else if (node.isLeaf()) {
            fill = Theme.series();
            label = Theme.onFill();
        } else {
            fill = Theme.internalNode();
            label = Theme.text();
        }
        g2.setColor(Theme.withAlpha(fill, alpha));
        g2.fill(circle);
        // Surface ring so overlapping marks stay readable.
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(Theme.withAlpha(Theme.surface(), alpha));
        g2.draw(circle);
        if (mark == NodeMark.NEXT || mark == NodeMark.PATH && !node.isLeaf()) {
            g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                    mark == NodeMark.NEXT ? new float[] {5f, 4f} : null, 0f));
            g2.setColor(Theme.withAlpha(Theme.accent(), alpha));
            g2.draw(new Ellipse2D.Double(p.getX() - r - 3, p.getY() - r - 3, 2 * r + 6, 2 * r + 6));
        }

        // Text inside: the symbol for leaves, the frequency for internal nodes.
        String inside = node.isLeaf() ? Symbols.label(node.getSymbol(), bytes) : shortNumber(node.getFrequency());
        float size = (float) (node.isLeaf() ? 15 * scale : 12.5 * scale);
        g2.setFont(Theme.font(size, Font.BOLD));
        FontMetrics fm = g2.getFontMetrics();
        while (fm.stringWidth(inside) > 2 * r - 6 && size > 7) {
            size -= 1;
            g2.setFont(Theme.font(size, Font.BOLD));
            fm = g2.getFontMetrics();
        }
        g2.setColor(Theme.withAlpha(label, alpha));
        g2.drawString(inside, (float) (p.getX() - fm.stringWidth(inside) / 2.0),
                (float) (p.getY() + (fm.getAscent() - fm.getDescent()) / 2.0));

        // Frequency under leaves.
        if (node.isLeaf() && scale >= 0.99 && alpha > 0.99) {
            g2.setFont(Theme.font(11.5f, Font.PLAIN));
            FontMetrics small = g2.getFontMetrics();
            String f = shortNumber(node.getFrequency());
            g2.setColor(Theme.withAlpha(Theme.textSecondary(), alpha));
            g2.drawString(f, (float) (p.getX() - small.stringWidth(f) / 2.0), (float) (p.getY() + r + small.getAscent() + (mark == NodeMark.MERGING ? 9 : 3)));
        }
    }

    private void drawCodeBubble(Graphics2D g2, Point2D leaf, String code) {
        if (leaf == null) {
            return;
        }
        g2.setFont(Theme.mono(15).deriveFont(Font.BOLD));
        FontMetrics fm = g2.getFontMetrics();
        String text = code.startsWith("found") ? code : "code " + code;
        double w = fm.stringWidth(text) + 18;
        double h = fm.getHeight() + 8;
        double x = leaf.getX() - w / 2;
        double y = leaf.getY() + R + 22;
        g2.setColor(Theme.accent());
        g2.fill(new RoundRectangle2D.Double(x, y, w, h, 10, 10));
        g2.setColor(Theme.onFill());
        g2.drawString(text, (float) (x + 9), (float) (y + 4 + fm.getAscent()));
    }

    private static String shortNumber(long n) {
        if (n < 10_000) {
            return Long.toString(n);
        }
        if (n < 1_000_000) {
            return Math.round(n / 1000.0) + "k";
        }
        if (n < 1_000_000_000) {
            return Math.round(n / 1_000_000.0) + "M";
        }
        return Math.round(n / 1_000_000_000.0) + "G";
    }

    // ------------------------------------------------------------ scrolling

    @Override
    public Dimension getPreferredSize() {
        return new Dimension((int) Math.ceil(contentWidth * zoom), (int) Math.ceil(contentHeight * zoom));
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return new Dimension(800, 420);
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        return 24;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        return orientation == SwingConstants.HORIZONTAL ? visible.width - 40 : visible.height - 40;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return getParent() != null && getParent().getWidth() > getPreferredSize().width;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return getParent() != null && getParent().getHeight() > getPreferredSize().height;
    }
}
