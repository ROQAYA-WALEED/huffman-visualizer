package huffman.ds;

import java.util.NoSuchElementException;

/**
 * A FIFO queue (first in, first out) built on {@link SinglyLinkedList}.
 * We add at the tail and remove from the head, so both operations are O(1).
 * The Huffman tree uses it for level-order (breadth-first) traversal.
 */
public class LinkedQueue<T> {

    private final SinglyLinkedList<T> list = new SinglyLinkedList<>();

    public boolean isEmpty() {
        return list.isEmpty();
    }

    public int size() {
        return list.size();
    }

    /** Adds to the back of the queue. O(1). */
    public void offer(T element) {
        list.addLast(element);
    }

    /** Removes from the front of the queue. O(1). */
    public T poll() {
        if (isEmpty()) {
            throw new NoSuchElementException("The queue is empty");
        }
        return list.removeFirst();
    }

    /** Looks at the front of the queue without removing it. O(1). */
    public T peek() {
        if (isEmpty()) {
            throw new NoSuchElementException("The queue is empty");
        }
        return list.getFirst();
    }

    @Override
    public String toString() {
        return list.toString();
    }
}
