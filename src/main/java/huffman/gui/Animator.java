package huffman.gui;

import javax.swing.Timer;
import java.util.function.DoubleConsumer;

/**
 * Runs a small animation: calls {@code onFrame} with a value going from 0 to 1 over a duration.
 * Uses a Swing timer, so all drawing stays on the UI thread.
 */
public final class Animator {

    private final Timer timer;
    private long startTime;
    private long durationMs;
    private DoubleConsumer onFrame;
    private Runnable onDone;

    public Animator() {
        timer = new Timer(15, e -> tick());
    }

    public void start(long durationMs, DoubleConsumer onFrame, Runnable onDone) {
        this.durationMs = Math.max(1, durationMs);
        this.onFrame = onFrame;
        this.onDone = onDone;
        this.startTime = System.currentTimeMillis();
        timer.restart();
        onFrame.accept(0);
    }

    public void stop() {
        timer.stop();
    }

    public boolean isRunning() {
        return timer.isRunning();
    }

    private void tick() {
        double t = Math.min(1.0, (System.currentTimeMillis() - startTime) / (double) durationMs);
        onFrame.accept(t);
        if (t >= 1.0) {
            timer.stop();
            if (onDone != null) {
                onDone.run();
            }
        }
    }

    /** Smooth start and end. */
    public static double easeInOut(double t) {
        return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
    }

    /** Fast start, gentle stop. */
    public static double easeOut(double t) {
        return 1 - Math.pow(1 - t, 3);
    }

    /** Slight overshoot, like a spring. */
    public static double easeOutBack(double t) {
        double c1 = 1.70158;
        double c3 = c1 + 1;
        return 1 + c3 * Math.pow(t - 1, 3) + c1 * Math.pow(t - 1, 2);
    }
}
