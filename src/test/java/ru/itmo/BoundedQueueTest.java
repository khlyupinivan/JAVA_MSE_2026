package ru.itmo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class BoundedQueueTest {

	// ------------------------------------------------------------------ //
	// Constructor //
	// ------------------------------------------------------------------ //

	@Test
	@DisplayName("Valid capacity creates empty queue")
	void validCapacity() {
		BoundedQueue<Integer> q = new BoundedQueue<>(5);
		assertEquals(0, q.size());
		assertTrue(q.isEmpty());
	}

	@Test
	@DisplayName("Zero capacity throws IllegalArgumentException")
	void zeroCapacity() {
		assertThrows(IllegalArgumentException.class, () -> new BoundedQueue<>(0));
	}

	@Test
	@DisplayName("Negative capacity throws IllegalArgumentException")
	void negativeCapacity() {
		assertThrows(IllegalArgumentException.class, () -> new BoundedQueue<>(-1));
	}

	// ------------------------------------------------------------------ //
	// offer() //
	// ------------------------------------------------------------------ //

	@Test
	@DisplayName("offer returns true")
	void offerReturnsTrue() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		assertTrue(q.offer(1));
	}

	@Test
	@DisplayName("offer null throws NullPointerException")
	void offerNull() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		assertThrows(NullPointerException.class, () -> q.offer(null));
	}

	@Test
	@DisplayName("offer increases size")
	void offerIncreasesSize() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		q.offer(1);
		assertEquals(1, q.size());
		q.offer(2);
		assertEquals(2, q.size());
	}

	@Test
	@DisplayName("offer beyond capacity evicts oldest element")
	void offerEvictsOldest() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		q.offer(1);
		q.offer(2);
		q.offer(3);
		q.offer(4);
		assertEquals(3, q.size());
		assertEquals(2, q.peek());
	}

	@Test
	@DisplayName("When full, offer evicts head and enqueues new element correctly")
	void offerWhenFullMaintainsStateCorrectly() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		q.offer(1);
		q.offer(2);
		q.offer(3);
		q.offer(4);
		assertEquals(3, q.size());
		assertEquals(2, q.peek());
		assertEquals(2, q.poll());
		assertEquals(3, q.poll());
		assertEquals(4, q.poll());
		assertTrue(q.isEmpty());
	}

	@Test
	@DisplayName("size does not exceed capacity after multiple offers")
	void sizeNeverExceedsCapacity() {
		BoundedQueue<Integer> q = new BoundedQueue<>(2);
		for (int i = 0; i < 10; i++) {
			q.offer(i);
			assertTrue(q.size() <= 2);
		}
	}

	@Test
	@DisplayName("After many evictions queue holds last N elements")
	void holdsLastNElements() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		for (int i = 1; i <= 7; i++)
			q.offer(i);
		assertEquals(5, q.poll());
		assertEquals(6, q.poll());
		assertEquals(7, q.poll());
	}

	// ------------------------------------------------------------------ //
	// poll() / remove() //
	// ------------------------------------------------------------------ //

	@Test
	@DisplayName("poll on empty queue returns null")
	void pollEmptyReturnsNull() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		assertNull(q.poll());
	}

	@Test
	@DisplayName("remove on empty queue throws NoSuchElementException")
	void removeEmptyThrows() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		assertThrows(NoSuchElementException.class, q::remove);
	}

	@Test
	@DisplayName("poll returns elements in FIFO order")
	void pollFifoOrder() {
		BoundedQueue<Integer> q = new BoundedQueue<>(5);
		q.offer(1);
		q.offer(2);
		q.offer(3);
		assertEquals(1, q.poll());
		assertEquals(2, q.poll());
		assertEquals(3, q.poll());
		assertNull(q.poll());
	}

	@Test
	@DisplayName("remove returns elements in FIFO order")
	void removeFifoOrder() {
		BoundedQueue<String> q = new BoundedQueue<>(3);
		q.offer("a");
		q.offer("b");
		assertEquals("a", q.remove());
		assertEquals("b", q.remove());
		assertThrows(NoSuchElementException.class, q::remove);
	}

	@Test
	@DisplayName("poll decreases size")
	void pollDecreasesSize() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		q.offer(1);
		q.offer(2);
		q.poll();
		assertEquals(1, q.size());
	}

	// ------------------------------------------------------------------ //
	// peek() / element() //
	// ------------------------------------------------------------------ //

	@Test
	@DisplayName("peek on empty queue returns null")
	void peekEmptyReturnsNull() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		assertNull(q.peek());
	}

	@Test
	@DisplayName("element on empty queue throws NoSuchElementException")
	void elementEmptyThrows() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		assertThrows(NoSuchElementException.class, q::element);
	}

	@Test
	@DisplayName("peek does not remove the element")
	void peekDoesNotRemove() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		q.offer(42);
		assertEquals(42, q.peek());
		assertEquals(1, q.size());
		assertEquals(42, q.peek());
	}

	@Test
	@DisplayName("element does not remove the element")
	void elementDoesNotRemove() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		q.offer(7);
		assertEquals(7, q.element());
		assertEquals(1, q.size());
	}

	// ------------------------------------------------------------------ //
	// Iterator //
	// ------------------------------------------------------------------ //

	@Test
	@DisplayName("Iterator traverses all elements in FIFO order")
	void iteratorOrder() {
		BoundedQueue<Integer> q = new BoundedQueue<>(4);
		q.offer(1);
		q.offer(2);
		q.offer(3);
		Iterator<Integer> it = q.iterator();
		assertEquals(1, it.next());
		assertEquals(2, it.next());
		assertEquals(3, it.next());
		assertFalse(it.hasNext());
	}

	@Test
	@DisplayName("hasNext returns false on empty queue")
	void hasNextEmpty() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		assertFalse(q.iterator().hasNext());
	}

	@Test
	@DisplayName("next on exhausted iterator throws NoSuchElementException")
	void nextExhausted() {
		BoundedQueue<Integer> q = new BoundedQueue<>(2);
		q.offer(1);
		Iterator<Integer> it = q.iterator();
		it.next();
		assertThrows(NoSuchElementException.class, it::next);
	}

	@Test
	@DisplayName("iterator remove deletes returned element")
	void iteratorRemove() {
		BoundedQueue<Integer> q = new BoundedQueue<>(5);
		q.offer(1);
		q.offer(2);
		q.offer(3);
		Iterator<Integer> it = q.iterator();
		it.next();
		it.remove();
		assertEquals(2, q.size());
		assertEquals(List.of(2, 3), List.copyOf(q));
	}

	@Test
	@DisplayName("iterator remove from middle preserves order of remaining elements")
	void iteratorRemoveFromMiddle() {
		BoundedQueue<Integer> q = new BoundedQueue<>(5);
		q.offer(1);
		q.offer(2);
		q.offer(3);
		q.offer(4);
		Iterator<Integer> it = q.iterator();
		it.next();
		it.next();
		it.remove();
		assertEquals(3, q.size());
		assertEquals(List.of(1, 3, 4), List.copyOf(q));
	}

	@Test
	@DisplayName("iterator remove without next throws IllegalStateException")
	void iteratorRemoveWithoutNext() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		q.offer(1);
		Iterator<Integer> it = q.iterator();
		assertThrows(IllegalStateException.class, it::remove);
	}

	@Test
	@DisplayName("iterator remove called twice throws IllegalStateException")
	void iteratorRemoveTwice() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		q.offer(1);
		q.offer(2);
		Iterator<Integer> it = q.iterator();
		it.next();
		it.remove();
		assertThrows(IllegalStateException.class, it::remove);
	}

	@Test
	@DisplayName("iterator can continue after remove")
	void iteratorContinuesAfterRemove() {
		BoundedQueue<Integer> q = new BoundedQueue<>(4);
		q.offer(1);
		q.offer(2);
		q.offer(3);
		Iterator<Integer> it = q.iterator();
		it.next();
		it.remove();
		assertTrue(it.hasNext());
		assertEquals(2, it.next());
		assertEquals(3, it.next());
		assertFalse(it.hasNext());
	}

	@Test
	@DisplayName("CME on offer during iteration")
	void cmeOnOffer() {
		BoundedQueue<Integer> q = new BoundedQueue<>(5);
		q.offer(1);
		q.offer(2);
		Iterator<Integer> it = q.iterator();
		it.next();
		q.offer(3);
		assertThrows(ConcurrentModificationException.class, it::next);
	}

	@Test
	@DisplayName("CME on poll during iteration")
	void cmeOnPoll() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		q.offer(1);
		q.offer(2);
		Iterator<Integer> it = q.iterator();
		it.next();
		q.poll();
		assertThrows(ConcurrentModificationException.class, it::next);
	}

	@Test
	@DisplayName("CME on remove() after external modification")
	void cmeOnIteratorRemoveAfterExternalModification() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		q.offer(1);
		q.offer(2);
		Iterator<Integer> it = q.iterator();
		it.next();
		q.poll();
		assertThrows(ConcurrentModificationException.class, it::remove);
	}

	@Test
	@DisplayName("Iterator traverses correctly after wrap-around in circular buffer")
	void iteratorAfterWrapAround() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		q.offer(1);
		q.offer(2);
		q.offer(3);
		q.poll();
		q.offer(4);
		assertEquals(List.of(2, 3, 4), List.copyOf(q));
	}

	// ------------------------------------------------------------------ //
	// Edge cases //
	// ------------------------------------------------------------------ //

	@Test
	@DisplayName("Capacity of 1: each offer replaces the element")
	void capacityOne() {
		BoundedQueue<Integer> q = new BoundedQueue<>(1);
		q.offer(1);
		q.offer(2);
		assertEquals(1, q.size());
		assertEquals(2, q.peek());
	}

	@Test
	@DisplayName("Queue is empty after polling all elements")
	void emptyAfterAllPolls() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		q.offer(1);
		q.offer(2);
		q.poll();
		q.poll();
		assertTrue(q.isEmpty());
		assertEquals(0, q.size());
	}

	@Test
	@DisplayName("Interleaved offer/poll maintains FIFO with wrap-around")
	void interleavedOfferPoll() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		q.offer(1);
		q.offer(2);
		assertEquals(1, q.poll());
		q.offer(3);
		q.offer(4);
		assertEquals(2, q.poll());
		assertEquals(3, q.poll());
		assertEquals(4, q.poll());
		assertNull(q.poll());
	}

	@Test
	@DisplayName("toString returns non-null")
	void toStringNotNull() {
		BoundedQueue<Integer> q = new BoundedQueue<>(3);
		q.offer(1);
		assertNotNull(q.toString());
	}
}