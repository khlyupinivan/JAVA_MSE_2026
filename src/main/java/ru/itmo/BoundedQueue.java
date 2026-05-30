package ru.itmo;

import java.util.AbstractCollection;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Queue;

/**
 * A capacity-bounded queue backed by a circular buffer.
 * 
 * <p>
 * Unlike a standard bounded queue that rejects new elements when full,
 * this implementation evicts the oldest element (head) to make room
 * for each new element. This makes {@link #offer(Object)} always succeed.
 * 
 * <p>
 * Internally uses a fixed-size array as a circular buffer with two pointers -
 * {@code head} (oldest element) and {@code tail} (next write position).
 * All core operations - {@link #offer}, {@link #poll}, {@link #peek} -
 * run in O(1) time.
 * 
 * <p>
 * This queue does not permit {@code null} elements. Attempting to insert
 * {@code null} via {@link #offer} will throw a {@link NullPointerException}.
 * 
 * <p>
 * The iterator returned by {@link #iterator()} traverses elements from
 * head to tail in FIFO order. It supports element removal via
 * {@link Iterator#remove()}, which shifts subsequent elements toward
 * the head in O(n) time.
 * 
 * <p>
 * If the queue is structurally modified at any time after the iterator
 * is created — except through the iterator's own {@link Iterator#remove()}
 * method — the iterator will throw a {@link ConcurrentModificationException}
 * on the next call to {@link Iterator#next()} or {@link Iterator#remove()}.
 *
 * @param <T> the type of elements held in this queue
 */
public class BoundedQueue<T> extends AbstractCollection<T> implements Queue<T> {

    private final Object[] buffer;
    private final int capacity;
    private int head;
    private int tail;
    private int size;
    private int modCount;

    /**
     * Creates a new {@code BoundedQueue} with the specified capacity.
     *
     * @param capacity the maximum number of elements the queue can hold
     * 
     * @throws IllegalArgumentException if {@code capacity} is less or equal zero
     */
    public BoundedQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive, got: " + capacity);
        }
        this.capacity = capacity;
        this.buffer = new Object[capacity];
        this.head = 0;
        this.tail = 0;
        this.size = 0;
        this.modCount = 0;
    }

    @Override
    public Iterator<T> iterator() {
        return new BoundedQueueIterator();
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public boolean offer(T t) {
        if (t == null) {
            throw new NullPointerException("BoundedQueue does not permit null elements");
        }
        if (size == capacity) {
            // remove head, displacing earliest element
            head = (head + 1) % capacity;
            size--;
        }
        buffer[tail] = t;
        tail = (tail + 1) % capacity;
        size++;
        modCount++;
        return true;
    }

    @Override
    public T remove() {
        T value = poll();
        if (value == null) {
            throw new NoSuchElementException("Queue is empty");
        }
        return value;
    }

    @Override
    @SuppressWarnings("unchecked")
    public T poll() {
        if (size == 0) {
            return null;
        }
        final T value = (T) buffer[head];
        buffer[head] = null;
        head = (head + 1) % capacity;
        size--;
        modCount++;
        return value;
    }

    @Override
    public T element() {
        T value = peek();
        if (value == null) {
            throw new NoSuchElementException("Queue is empty");
        }
        return value;
    }

    @Override
    @SuppressWarnings("unchecked")
    public T peek() {
        if (size == 0) {
            return null;
        }
        return (T) buffer[head];
    }

    @Override
    public String toString() {
        return super.toString();
    }

    private class BoundedQueueIterator implements Iterator<T> {

        private int remaining;
        private int cursor;
        private int lastReturnedIndex;
        private int expectedModCount;

        BoundedQueueIterator() {
            this.remaining = size;
            this.cursor = head;
            this.lastReturnedIndex = -1;
            this.expectedModCount = modCount;
        }

        @Override
        public boolean hasNext() {
            return remaining > 0;
        }

        @Override
        @SuppressWarnings("unchecked")
        public T next() {
            checkForComodification();
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            lastReturnedIndex = cursor;
            T value = (T) buffer[cursor];
            cursor = (cursor + 1) % capacity;
            remaining--;
            return value;
        }

        @Override
        public void remove() {
            if (lastReturnedIndex == -1) {
                throw new IllegalStateException("next() has not been called");
            }
            checkForComodification();

            for (int i = 0; i < remaining; i++) {
                int cur = (lastReturnedIndex + i) % capacity;
                int next = (lastReturnedIndex + i + 1) % capacity;
                buffer[cur] = buffer[next];
            }
            tail = (tail - 1 + capacity) % capacity;
            buffer[tail] = null;
            size--;

            cursor = lastReturnedIndex;
            lastReturnedIndex = -1;
            modCount++;
            expectedModCount = modCount;
        }

        private void checkForComodification() {
            if (modCount != expectedModCount) {
                throw new ConcurrentModificationException();
            }
        }
    }
}