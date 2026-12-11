package huffman.core;

/** Receives progress updates from long operations (0.0 = start, 1.0 = done). */
@FunctionalInterface
public interface ProgressListener {

    void onProgress(double fraction);

    /** Calls the listener if there is one, and stops the work if the thread was cancelled. */
    static void report(ProgressListener listener, long done, long total) {
        if (Thread.currentThread().isInterrupted()) {
            throw new CancelledException();
        }
        if (listener != null && total > 0) {
            listener.onProgress(Math.min(1.0, (double) done / total));
        }
    }

    /** Thrown when the user cancels an operation. */
    class CancelledException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public CancelledException() {
            super("Operation cancelled");
        }
    }
}
