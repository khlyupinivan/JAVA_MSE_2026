package ru.itmo;

import java.util.AbstractCollection;
import java.util.Collection;
import java.util.Iterator;
import java.util.Set;

public class Multiset<E> extends AbstractCollection<E> {
	/**
	 * Хранит элементы и количество их вхождений.
	 * Как и требуется LinkedHashMap даёт порядок по первому добавлению ключа.
	 */
	private final LinkedHashMap<E, Integer> map = new LinkedHashMap<>();

	private int size;
	
	@Override
	public int size(){
		return size;	
	}

	public Multiset() {

	}

	public Multiset(Collection<? extends E> c) {
		addAll(c);
	}

	@Override
	public boolean contains(Object o) {
		return map.containsKey(o);
	}

	@Override
	public boolean add(E e) {
		Integer cnt = map.get(e);
		if (cnt == null) {
			map.put(e, 1);
		} else {
			map.put(e, cnt + 1);
		}
		size++;
		return true;
	}

	@Override
	public boolean addAll(Collection<? extends E> c) {
		boolean modified = false;
		// Возвращает true, если было изменено хоть 1 раз.
		for (E e : c) {
			modified |= add(e);
		}
		return modified;
	}

	/**
	 * remove удаляет ровно одно вхождение.
	 */
	@Override
	public boolean remove(Object o) {
		Integer cnt = map.get(o);
		if (cnt == null) {
			return false;
		}
		if (cnt == 1) {
			map.remove(o);
		} else {
			// ключ уже есть => приведение допустимо
			map.put((E) o, cnt - 1);
		}
		size--;
		return true;
	}

	@Override
	public void clear() {
		map.clear();
		size = 0;
	}

	/**
	 * Returns the number of occurrences of an element in this multiset.
	 * <p>
	 * Expected complexity: Same as `contains`
	 */
	public int count(Object element) {
		Integer cnt = map.get(element);
		return cnt == null ? 0 : cnt;
	}

	/**
	 * Returns the set of distinct elements contained in this multiset.
	 * <p>
	 * Expected complexity: O(1)
	 */
	public Set<E> elementSet() {
		return new ElementSet();
	}

	/**
	 * Returns the set of entries representing the data of this multiset.
	 * <p>
	 * Expected complexity: O(1)
	 */
	public Set<Entry<E>> entrySet() {
		throw new UnsupportedOperationException("Not supported yet.");
	}

	/**
	 * Elements that occur multiple times in the multiset will appear multiple times in this iterator.
	 * <p>
	 * Expected complexity: O(1)
	 */
	@Override
	public Iterator<E> iterator() {
		return new MultisetIterator();
	}

	public static class Entry<E> {
		private final E element;
        private final int count;

		public Entry(E element, int count) {
            this.element = element;
            this.count = count;
        }

		public E getElement() {
			return element;	
		}

		public int getCount() {
			return count;
		}
	}

	// -------- MultisetIterator --------

	private class MultisetIterator implements Iterator<E> {
		// итератор по уникальным элементам
		private final Iterator<Map.Entry<E, Integer>> entryIterator = map.entrySet().iterator();

		private Map.Entry<E, Integer> currentEntry = null;
		// сколько вхождений текущего элемента ещё нужно вернуть
		private int remainingInCurrent = 0;

		private boolean canRemove = false;

		@Override
		public boolean hasNext() {
			return remainingInCurrent > 0 || entryIterator.hasNext();
		}

		@Override
		public E next() {
			if (!hasNext()) {
				throw new NoSuchElementException();
			}
			if (remainingInCurrent == 0) {
				currentEntry = entryIterator.next();
				remainingInCurrent = currentEntry.getValue();
			}
			remainingInCurrent--;
			canRemove = true;
			return currentEntry.getKey();
		}

		/**
		 * remove() удаляет ОДНО вхождение последнего возвращённого элемента.
		 */
		@Override
		public void remove() {
			if (!canRemove) {
				throw new IllegalStateException();
			}
			canRemove = false;

			int cnt = currentEntry.getValue();
			if (cnt == 1) {
				// удаляем ключ полностью
				entryIterator.remove(); // корректно чистит map
				currentEntry = null;
				remainingInCurrent = 0;
			} else {
				int newCnt = cnt - 1;
				currentEntry.setValue(newCnt);
			}
			size--;
		}
	}

	// -------- elementSet() view --------

	private class ElementSet extends AbstractSet<E> {

		@Override
		public Iterator<E> iterator() {
			return new ElementSetIterator();
		}

		@Override
		public int size() {
			return map.size();
		}
	}

	private class ElementSetIterator implements Iterator<E> {

		private final Iterator<Map.Entry<E, Integer>> entryIterator = map.entrySet().iterator();
		private Map.Entry<E, Integer> lastReturned = null;

		@Override
		public boolean hasNext() {
			return entryIterator.hasNext();
		}

		@Override
		public E next() {
			lastReturned = entryIterator.next();
			return lastReturned.getKey();
		}

		/**
		 * Удаляет одно вхождения соответствующего элемента.
		 */
		@Override
		public void remove() {
			
			Object o = lastReturned.getKey();
			Integer cnt = map.get(o);
			if (cnt == null) {
				return false;
			}
			if (cnt == 1) {
				map.remove(o);
			} else {
				// ключ уже есть => приведение допустимо
				map.put((E) o, cnt - 1);
			}
			size--;
			return true;
		}
	}
}
