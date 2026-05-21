package ru.itmo;

import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NavigableSet;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.SortedSet;
import java.util.Spliterator;
import java.util.TreeSet;

public class ArraySet<E extends Comparable<? super E>>
        extends AbstractSet<E> implements NavigableSet<E> {

    private final ArrayList<E> storage;
    private final ArraySet<E> root;

    private final Comparator<? super E> comparator;

    // Границы view по значению
    private final E fromValue;
    private final boolean fromInclusive;
    private final E toValue;
    private final boolean toInclusive;

    private final int direction;

    public ArraySet() {
        this(Comparator.naturalOrder());
    }

    /**
     * Создаёт пустое множество с заданным компаратором.
     *
     * @param comparator компаратор для сравнения элементов,
     *                   может быть {@code null} для использования natural order
     */
    public ArraySet(Comparator<? super E> comparator) {
        this.storage = new ArrayList<>();
        this.root = null; // сам корень
        this.comparator = comparator;
        this.fromValue = null;
        this.fromInclusive = true;
        this.toValue = null;
        this.toInclusive = false;
        this.direction = 1;
    }

    public ArraySet(Collection<E> collection) {
        this(collection, Comparator.naturalOrder());
    }

    /**
     * Создаёт множество из коллекции, удаляя дубликаты и
     * сортируя элементы с помощью указанного компаратора.
     *
     * @param collection исходная коллекция элементов
     * @param comparator компаратор, может быть {@code null} для natural order
     */
    public ArraySet(Collection<E> collection,
            Comparator<? super E> comparator) {
        this.comparator = comparator;
        TreeSet<E> tmp;
        if (comparator == null) {
            tmp = new TreeSet<>();
        } else {
            tmp = new TreeSet<>(comparator);
        }
        tmp.addAll(collection);
        this.storage = new ArrayList<>(tmp);
        this.root = null;
        this.fromValue = null;
        this.fromInclusive = true;
        this.toValue = null;
        this.toInclusive = false;
        this.direction = 1;
    }

    // -------- Приватный конструктор view --------

    private ArraySet(ArraySet<E> root,
            E fromValue, boolean fromInclusive,
            E toValue, boolean toInclusive,
            int direction) {
        this.root = root;
        this.storage = null; // данные хранятся в root
        this.comparator = root.comparator;
        this.fromValue = fromValue;
        this.fromInclusive = fromInclusive;
        this.toValue = toValue;
        this.toInclusive = toInclusive;
        this.direction = direction;
    }

    private boolean isRoot() {
        return root == null;
    }

    private ArraySet<E> root() {
        return isRoot() ? this : root;
    }

    private ArrayList<E> data() {
        return root().storage;
    }

    private int sizeInternal() {
        return bounds().size;
    }

    // -------- Сравнение и бинпоиск --------

    private int cmp(E a, E b) {
        if (comparator != null) {
            return comparator.compare(a, b);
        }
        return ((Comparable<? super E>) a).compareTo(b);
    }

    private int binarySearchGlobal(E key) {
        return Collections.binarySearch(data(), key, comparator);
    }

    // информация о границах текущей view
    private static final class Bounds {
        final int lo;
        final int hi;
        final int size;

        Bounds(int lo, int hi) {
            this.lo = lo;
            this.hi = hi;
            this.size = Math.max(0, hi - lo);
        }

        boolean isEmpty() {
            return size == 0;
        }
    }

    // пересчитать границы view по значениям
    private Bounds bounds() {
        ArrayList<E> arr = data();
        int n = arr.size();

        int lo = 0;
        int hi = n;

        if (fromValue != null) {
            int pos = Collections.binarySearch(arr, fromValue, comparator);
            if (pos < 0) {
                pos = -pos - 1;
            } else {
                if (!fromInclusive) {
                    pos++;
                }
            }
            lo = Math.max(lo, pos);
        }

        if (toValue != null) {
            int pos = Collections.binarySearch(arr, toValue, comparator);
            if (pos < 0) {
                pos = -pos - 1;
            } else {
                if (toInclusive) {
                    pos++;
                }
            }
            hi = Math.min(hi, pos);
        }

        if (lo > hi) {
            lo = hi;
        }

        return new Bounds(lo, hi);
    }

    private E getByIndexInView(int idx) {
        Bounds b = bounds();
        if (idx < 0 || idx >= b.size) {
            throw new IndexOutOfBoundsException();
        }
        int realIndex = direction == 1
                ? b.lo + idx
                : b.hi - 1 - idx;
        return data().get(realIndex);
    }

    private int lowerBoundInView(E key) {
        Bounds b = bounds();
        ArrayList<E> arr = data();
        int lo = b.lo;
        int hi = b.hi;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            E mv = arr.get(mid);
            int c = cmp(mv, key);
            if (c < 0) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    private int upperBoundInView(E key) {
        Bounds b = bounds();
        ArrayList<E> arr = data();
        int lo = b.lo;
        int hi = b.hi;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            E mv = arr.get(mid);
            int c = cmp(mv, key);
            if (c <= 0) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    // ---------------- Set ----------------

    @Override
    public boolean add(E e) {
        Objects.requireNonNull(e);
        ArraySet<E> r = root();
        ArrayList<E> arr = r.storage;

        int pos = r.binarySearchGlobal(e);
        if (pos >= 0) {
            return false;
        }
        int insertPos = -pos - 1;
        arr.add(insertPos, e);
        return true;
    }

    @Override
    public boolean contains(Object o) {
        if (o == null) {
            return false;
        }
        @SuppressWarnings("unchecked")
        E key = (E) o;
        Bounds b = bounds();
        ArrayList<E> arr = data();

        int lo = b.lo;
        int hi = b.hi - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            int c = cmp(arr.get(mid), key);
            if (c < 0) {
                lo = mid + 1;
            } else if (c > 0) {
                hi = mid - 1;
            } else {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean remove(Object o) {
        if (o == null) {
            return false;
        }
        @SuppressWarnings("unchecked")
        E key = (E) o;
        ArraySet<E> r = root();
        ArrayList<E> arr = r.storage;
        int pos = r.binarySearchGlobal(key);
        if (pos < 0) {
            return false;
        }
        Bounds b = bounds();
        if (pos < b.lo || pos >= b.hi) {
            return false;
        }
        arr.remove(pos);
        return true;
    }

    @Override
    public Iterator<E> iterator() {
        return new ASIterator(false);
    }

    @Override
    public int size() {
        return bounds().size;
    }

    @Override
    public void clear() {
        root().storage.clear();
    }

    // -------- Внутренний итератор --------

    private final class ASIterator implements Iterator<E> {
        private int cursor;
        private int lastRet = -1;
        private final boolean reverse;
        private int expectedModCount;

        ASIterator(boolean reverse) {
            this.reverse = reverse;
            this.expectedModCount = root().storage.size();
            if (reverse) {
                cursor = sizeInternal() - 1;
            } else {
                cursor = 0;
            }
        }

        private void checkMod() {
            if (expectedModCount != root().storage.size()) {
                throw new ConcurrentModificationException();
            }
        }

        @Override
        public boolean hasNext() {
            if (reverse) {
                return cursor >= 0;
            } else {
                return cursor < sizeInternal();
            }
        }

        @Override
        public E next() {
            checkMod();
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            lastRet = cursor;
            E res = getByIndexInView(cursor);
            if (reverse) {
                cursor--;
            } else {
                cursor++;
            }
            return res;
        }

        @Override
        public void remove() {
            checkMod();
            if (lastRet < 0) {
                throw new IllegalStateException();
            }
            E toRemove = getByIndexInView(lastRet);
            ArraySet.this.remove(toRemove);
            expectedModCount = root().storage.size();
            if (!reverse) {
                cursor = lastRet;
            } else {
                cursor = lastRet - 1;
            }
            lastRet = -1;
        }
    }

    // ---------------- SortedSet ----------------

    @Override
    public Comparator<? super E> comparator() {
        return comparator;
    }

    @Override
    public E first() {
        Bounds b = bounds();
        if (b.isEmpty()) {
            throw new NoSuchElementException();
        }
        if (direction == 1) {
            return data().get(b.lo);
        } else {
            return data().get(b.hi - 1);
        }
    }

    @Override
    public E last() {
        Bounds b = bounds();
        if (b.isEmpty()) {
            throw new NoSuchElementException();
        }
        if (direction == 1) {
            return data().get(b.hi - 1);
        } else {
            return data().get(b.lo);
        }
    }

    @Override
    public Spliterator<E> spliterator() {
        throw new UnsupportedOperationException();
    }

    // ---------------- NavigableSet ----------------

    @Override
    public E lower(E e) {
        Objects.requireNonNull(e);
        Bounds b = bounds();
        if (b.isEmpty()) {
            return null;
        }

        int pos = lowerBoundInView(e) - 1;
        if (pos < b.lo) {
            return null;
        }
        return data().get(pos);
    }

    @Override
    public E floor(E e) {
        Objects.requireNonNull(e);
        Bounds b = bounds();
        if (b.isEmpty()) {
            return null;
        }

        int pos = lowerBoundInView(e);
        ArrayList<E> arr = data();

        if (pos < b.hi && cmp(arr.get(pos), e) == 0) {
            return arr.get(pos);
        }
        pos--;
        if (pos < b.lo) {
            return null;
        }
        return arr.get(pos);
    }

    @Override
    public E ceiling(E e) {
        Objects.requireNonNull(e);
        Bounds b = bounds();
        if (b.isEmpty()) {
            return null;
        }
        int pos = lowerBoundInView(e);
        if (pos >= b.hi) {
            return null;
        }
        return data().get(pos);
    }

    @Override
    public E higher(E e) {
        Objects.requireNonNull(e);
        Bounds b = bounds();
        if (b.isEmpty()) {
            return null;
        }
        int pos = upperBoundInView(e);
        if (pos >= b.hi) {
            return null;
        }
        return data().get(pos);
    }

    @Override
    public E pollFirst() {
        Bounds b = bounds();
        if (b.isEmpty()) {
            return null;
        }
        E res = first();
        remove(res);
        return res;
    }

    @Override
    public E pollLast() {
        Bounds b = bounds();
        if (b.isEmpty()) {
            return null;
        }
        E res = last();
        remove(res);
        return res;
    }

    @Override
    public NavigableSet<E> descendingSet() {
        return new ArraySet<>(root(),
                fromValue, fromInclusive,
                toValue, toInclusive,
                -direction);
    }

    @Override
    public Iterator<E> descendingIterator() {
        return new ASIterator(true);
    }

    @Override
    public NavigableSet<E> subSet(E fromElement,
            boolean fromInclusive,
            E toElement,
            boolean toInclusive) {
        Objects.requireNonNull(fromElement);
        Objects.requireNonNull(toElement);
        if (cmp(fromElement, toElement) > 0) {
            throw new IllegalArgumentException("fromElement > toElement");
        }

        E newFrom = this.fromValue;
        boolean newFromInc = this.fromInclusive;
        if (newFrom == null || cmp(fromElement, newFrom) > 0
                || (cmp(fromElement, newFrom) == 0 && fromInclusive && !newFromInc)) {
            newFrom = fromElement;
            newFromInc = fromInclusive;
        }

        E newTo = this.toValue;
        boolean newToInc = this.toInclusive;
        if (newTo == null || cmp(toElement, newTo) < 0
                || (cmp(toElement, newTo) == 0 && !toInclusive && newToInc)) {
            newTo = toElement;
            newToInc = toInclusive;
        }

        return new ArraySet<>(root(), newFrom, newFromInc, newTo, newToInc, direction);
    }

    @Override
    public SortedSet<E> subSet(E fromElement, E toElement) {
        return subSet(fromElement, true, toElement, false);
    }

    @Override
    public NavigableSet<E> headSet(E toElement, boolean inclusive) {
        return subSet(first(), true, toElement, inclusive);
    }

    @Override
    public SortedSet<E> headSet(E toElement) {
        return headSet(toElement, false);
    }

    @Override
    public NavigableSet<E> tailSet(E fromElement, boolean inclusive) {
        return subSet(fromElement, inclusive, last(), true);
    }

    @Override
    public SortedSet<E> tailSet(E fromElement) {
        return tailSet(fromElement, true);
    }
}