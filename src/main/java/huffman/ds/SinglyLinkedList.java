package huffman.ds;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * A singly linked list that keeps a pointer to both the first node (head) and the last node (tail).
 *
 * <pre>
 *   head                      tail
 *    |                         |
 *  [ A | -]--> [ B | -]--> [ C | null ]
 * </pre>
 *
 * <p>Costs: addFirst, addLast, removeFirst are O(1). removeLast is O(n) because we must
 * walk from the head to find the node before the tail (there is no "previous" pointer).
 */
public class SinglyLinkedList<T> implements Iterable<T> {

    /** One box in the chain: a value and a link to the next box. */
    private static class Node<T> {
        T data;
        Node<T> next;

        Node(T data) {
            this.data = data;
        }
    }

    private Node<T> head;
    private Node<T> tail;
    private int size;

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    public T getFirst() {
        if (isEmpty()) {
            throw new NoSuchElementException("The list is empty");
        }
        return head.data;
    }

    public T getLast() {
        if (isEmpty()) {
            throw new NoSuchElementException("The list is empty");
        }
        return tail.data;
    }

    public void addFirst(T data) {
        Node<T> node = new Node<>(data);
        node.next = head;
        head = node;
        if (tail == null) {
            tail = node;
        }
        size++;
    }

    public void addLast(T data) {
        Node<T> node = new Node<>(data);
        if (isEmpty()) {
            head = node;
        } else {
            tail.next = node;
        }
        tail = node;
        size++;
    }

    public T removeFirst() {
        if (isEmpty()) {
            throw new NoSuchElementException("The list is empty");
        }
        T data = head.data;
        head = head.next;
        size--;
        if (head == null) {
            tail = null;        // the list became empty
        }
        return data;
    }

    public T removeLast() {
        if (isEmpty()) {
            throw new NoSuchElementException("The list is empty");
        }
        T data = tail.data;
        if (head == tail) {     // only one element
            head = null;
            tail = null;
        } else {
            Node<T> beforeTail = head;
            while (beforeTail.next != tail) {
                beforeTail = beforeTail.next;
            }
            beforeTail.next = null;
            tail = beforeTail;
        }
        size--;
        return data;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private Node<T> current = head;

            @Override
            public boolean hasNext() {
                return current != null;
            }

            @Override
            public T next() {
                if (current == null) {
                    throw new NoSuchElementException();
                }
                T data = current.data;
                current = current.next;
                return data;
            }
        };
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        for (Node<T> n = head; n != null; n = n.next) {
            sb.append(n.data);
            if (n.next != null) {
                sb.append(" -> ");
            }
        }
        return sb.append("]").toString();
    }
}
