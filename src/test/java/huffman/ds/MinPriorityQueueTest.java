package huffman.ds;

import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;
import java.util.PriorityQueue;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class MinPriorityQueueTest {

    @Test
    void emptyQueue() {
        MinPriorityQueue<Integer> q = new MinPriorityQueue<>();
        assertTrue(q.isEmpty());
        assertEquals(0, q.size());
        assertThrows(NoSuchElementException.class, q::poll);
        assertThrows(NoSuchElementException.class, q::peek);
    }

    @Test
    void rejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> new MinPriorityQueue<Integer>().add(null));
    }

    @Test
    void singleElement() {
        MinPriorityQueue<Integer> q = new MinPriorityQueue<>();
        q.add(7);
        assertEquals(7, q.peek());
        assertEquals(7, q.poll());
        assertTrue(q.isEmpty());
    }

    @Test
    void pollsInSortedOrderWithDuplicates() {
        MinPriorityQueue<Integer> q = new MinPriorityQueue<>();
        int[] values = {5, 3, 8, 3, 1, 9, 1, 5, 0, 2};
        for (int v : values) {
            q.add(v);
        }
        int previous = Integer.MIN_VALUE;
        int count = 0;
        while (!q.isEmpty()) {
            int v = q.poll();
            assertTrue(v >= previous, "out of order");
            previous = v;
            count++;
        }
        assertEquals(values.length, count);
    }

    @Test
    void matchesJavaPriorityQueueOnRandomOperations() {
        Random random = new Random(42);
        MinPriorityQueue<Integer> mine = new MinPriorityQueue<>();
        PriorityQueue<Integer> reference = new PriorityQueue<>();
        for (int i = 0; i < 100_000; i++) {
            if (reference.isEmpty() || random.nextInt(3) > 0) {
                int v = random.nextInt(1000);
                mine.add(v);
                reference.add(v);
            } else {
                assertEquals(reference.peek(), mine.peek());
                assertEquals(reference.poll(), mine.poll());
            }
            assertEquals(reference.size(), mine.size());
        }
    }

    @Test
    void heapPropertyHoldsInArray() {
        MinPriorityQueue<Integer> q = new MinPriorityQueue<>();
        Random random = new Random(1);
        for (int i = 0; i < 500; i++) {
            q.add(random.nextInt(100));
        }
        var array = q.toList();
        for (int i = 1; i < array.size(); i++) {
            assertTrue(array.get((i - 1) / 2) <= array.get(i), "parent bigger than child at " + i);
        }
    }
}
