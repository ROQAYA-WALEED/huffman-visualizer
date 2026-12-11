package huffman.ds;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class SinglyLinkedListTest {

    @Test
    void emptyListThrows() {
        SinglyLinkedList<String> list = new SinglyLinkedList<>();
        assertTrue(list.isEmpty());
        assertThrows(NoSuchElementException.class, list::getFirst);
        assertThrows(NoSuchElementException.class, list::getLast);
        assertThrows(NoSuchElementException.class, list::removeFirst);
        assertThrows(NoSuchElementException.class, list::removeLast);
    }

    @Test
    void removeLastOnSingleElement() {          // used to throw NullPointerException
        SinglyLinkedList<Integer> list = new SinglyLinkedList<>();
        list.addLast(1);
        assertEquals(1, list.removeLast());
        assertTrue(list.isEmpty());
        list.addLast(2);                         // list must still work afterwards
        assertEquals(2, list.getFirst());
        assertEquals(2, list.getLast());
    }

    @Test
    void removeFirstUntilEmptyResetsTail() {
        SinglyLinkedList<Integer> list = new SinglyLinkedList<>();
        list.addLast(1);
        list.addLast(2);
        list.removeFirst();
        list.removeFirst();
        assertTrue(list.isEmpty());
        assertThrows(NoSuchElementException.class, list::getLast);
        list.addLast(3);
        assertEquals(3, list.getFirst());
        assertEquals(3, list.getLast());
        assertEquals(1, list.size());
    }

    @Test
    void mixedOperationsKeepOrder() {
        SinglyLinkedList<Integer> list = new SinglyLinkedList<>();
        list.addLast(2);
        list.addFirst(1);
        list.addLast(3);
        list.addLast(4);
        assertEquals(4, list.removeLast());
        assertEquals(1, list.removeFirst());
        List<Integer> items = new ArrayList<>();
        list.forEach(items::add);
        assertEquals(List.of(2, 3), items);
        assertEquals("[2 -> 3]", list.toString());
        assertEquals(2, list.size());
    }

    @Test
    void queueIsFifo() {
        LinkedQueue<String> q = new LinkedQueue<>();
        q.offer("a");
        q.offer("b");
        q.offer("c");
        assertEquals("a", q.peek());
        assertEquals("a", q.poll());
        assertEquals("b", q.poll());
        q.offer("d");
        assertEquals("c", q.poll());
        assertEquals("d", q.poll());
        assertTrue(q.isEmpty());
        assertThrows(NoSuchElementException.class, q::poll);
        assertThrows(NoSuchElementException.class, q::peek);
    }
}
