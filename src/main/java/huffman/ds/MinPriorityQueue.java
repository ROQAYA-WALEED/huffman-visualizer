package huffman.ds;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * A min-priority queue built on a binary heap stored in an array list.
 *
 * <p>The heap rule: every parent is smaller than (or equal to) its children,
 * so the smallest element is always at index 0.
 * For the element at index {@code i}:
 * <ul>
 *   <li>its parent is at {@code (i - 1) / 2}</li>
 *   <li>its left child is at {@code 2 * i + 1}</li>
 *   <li>its right child is at {@code 2 * i + 2}</li>
 * </ul>
 *
 * <p>Costs: {@code add} and {@code poll} are O(log n), {@code peek} and {@code size} are O(1).
 * Huffman's algorithm uses this queue to always pick the two least frequent nodes.
 */
public class MinPriorityQueue<T extends Comparable<T>> {

    private final List<T> heap = new ArrayList<>();

    /** Number of elements in the queue. */
    public int size() {
        return heap.size();
    }

    public boolean isEmpty() {
        return heap.isEmpty();
    }

    /** Adds an element: put it at the end, then move it up until the heap rule holds. O(log n). */
    public void add(T element) {
        if (element == null) {
            throw new IllegalArgumentException("Cannot add null to the queue");
        }
        heap.add(element);
        siftUp(heap.size() - 1);
    }

    /** Returns the smallest element without removing it. O(1). */
    public T peek() {
        if (isEmpty()) {
            throw new NoSuchElementException("The queue is empty");
        }
        return heap.get(0);
    }

    /**
     * Removes and returns the smallest element: move the last element to the top,
     * then move it down until the heap rule holds. O(log n).
     */
    public T poll() {
        if (isEmpty()) {
            throw new NoSuchElementException("The queue is empty");
        }
        T smallest = heap.get(0);
        T last = heap.remove(heap.size() - 1);   // remove by index: O(1)
        if (!heap.isEmpty()) {
            heap.set(0, last);
            siftDown(0);
        }
        return smallest;
    }

    /** A copy of the elements in heap (array) order, useful for visualizing the heap. */
    public List<T> toList() {
        return new ArrayList<>(heap);
    }

    private void siftUp(int index) {
        while (index > 0) {
            int parent = (index - 1) / 2;
            if (less(index, parent)) {
                swap(index, parent);
                index = parent;
            } else {
                return;
            }
        }
    }

    private void siftDown(int index) {
        while (true) {
            int left = 2 * index + 1;
            int right = 2 * index + 2;
            int smallest = index;
            if (left < heap.size() && less(left, smallest)) {
                smallest = left;
            }
            if (right < heap.size() && less(right, smallest)) {
                smallest = right;
            }
            if (smallest == index) {
                return;
            }
            swap(index, smallest);
            index = smallest;
        }
    }

    private boolean less(int i, int j) {
        return heap.get(i).compareTo(heap.get(j)) < 0;
    }

    private void swap(int i, int j) {
        T temp = heap.get(i);
        heap.set(i, heap.get(j));
        heap.set(j, temp);
    }

    @Override
    public String toString() {
        return heap.toString();
    }
}
