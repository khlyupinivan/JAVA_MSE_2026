package ru.itmo;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Collection;

/**
 * SmartList – список, оптимизированный под небольшое количество элементов.
 *
 * Хранение:
 * size == 0: data == null
 * size == 1: data == E (единственный элемент)
 * 2 <= size <= 5: data == Object[5], первые size элементов заполнены
 * size > 5: data == ArrayList<E> (все элементы там)
 */
public class SmartList<E> extends AbstractList<E> {
    private int size;
    private Object data;

    public SmartList() {
        size = 0;
        data = null;
    }

    public SmartList(Collection<E> c) {
        this();
        if (c == null || c.isEmpty()) {
            return;
        }
        int n = c.size();
        if (n == 1) {
            size = 1;
            data = c.iterator().next();
        } else if (n <= 5) {
            Object[] arr = new Object[5];
            int i = 0;
            for (E e : c) {
                arr[i++] = e;
            }
            size = n;
            data = arr;
        } else {
            ArrayList<E> list = new ArrayList<>(c);
            size = n;
            data = list;
        }
    }

    @Override
    public int size() {
        return size;
    }

    @SuppressWarnings("unchecked")
    @Override
    public E get(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }
        if (size == 1) {
            return (E) data;
        } else if (size <= 5) {
            Object[] arr = (Object[]) data;
            return (E) arr[index];
        } else {
            return ((List<E>) data).get(index);
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public E set(int index, E element) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }
        if (size == 1) {
            E old = (E) data;
            data = element;
            return old;
        } else if (size <= 5) {
            Object[] arr = (Object[]) data;
            E old = (E) arr[index];
            arr[index] = element;
            return old;
        } else {
            return ((List<E>) data).set(index, element);
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public void add(int index, E element) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }

        // Пустой -> 1 элемент
        if (size == 0) {
            data = element;
            size = 1;
            return;
        }

        // 1 элемент -> массив элементов
        if (size == 1) {
            Object single = data;
            Object[] arr = new Object[5];
            if (index == 0) {
                arr[0] = element;
                arr[1] = single;
            } else {
                arr[0] = single;
                arr[1] = element;
            }
            data = arr;
            size = 2;
            return;
        }

        // массив с изменением его size
        if (size >= 2 && size < 5) {
            Object[] arr = (Object[]) data;
            System.arraycopy(arr, index, arr, index + 1, size - index);
            arr[index] = element;
            size++;
            return;
        }

        // Массив -> ArrayList
        if (size == 5) {
            Object[] arr = (Object[]) data;
            ArrayList<E> list = new ArrayList<>(size + 1);
            for (int i = 0; i < size; i++) {
                list.add((E) arr[i]);
            }
            list.add(index, element);
            data = list;
            size++;
            return;
        }

        // ArrayList сам умеет добавлять
        ((List<E>) data).add(index, element);
        size++;
    }

    @Override
    public boolean add(E e) {
        add(size, e);
        return true;
    }

    @SuppressWarnings("unchecked")
    @Override
    public E remove(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }

        // 1 элемент -> Пустой
        if (size == 1) {
            E old = (E) data;
            data = null;
            size = 0;
            return old;
        }

        // массив -> массив | 1 элемент
        if (size >= 2 && size <= 5) {
            Object[] arr = (Object[]) data;
            E old = (E) arr[index];
            System.arraycopy(arr, index + 1, arr, index, size - index - 1);
            arr[size - 1] = null;
            size--;
            if (size == 1) {
                data = arr[0];
            }
            return old;
        }

        // ArrayList -> ArrayList | масиив
        List<E> list = (List<E>) data;
        E old = list.remove(index);
        size--;
        if (size == 5) {
            Object[] arr = new Object[5];
            for (int i = 0; i < size; i++) {
                arr[i] = list.get(i);
            }
            data = arr;
        }
        return old;
    }

    @SuppressWarnings("unchecked")
    @Override
    public boolean remove(Object o) {
        if (size == 0)
            return false;

        if (size == 1) {
            if (Objects.equals(data, o)) {
                data = null;
                size = 0;
                return true;
            }
            return false;
        }

        if (size <= 5) {
            Object[] arr = (Object[]) data;
            for (int i = 0; i < size; i++) {
                if (Objects.equals(arr[i], o)) {
                    System.arraycopy(arr, i + 1, arr, i, size - i - 1);
                    arr[size - 1] = null;
                    size--;
                    if (size == 1)
                        data = arr[0];
                    return true;
                }
            }
            return false;
        }

        List<E> list = (List<E>) data;
        int idx = list.indexOf(o);
        if (idx < 0)
            return false;
        list.remove(idx);
        size--;
        if (size == 5) {
            Object[] arr = new Object[5];
            for (int i = 0; i < size; i++) {
                arr[i] = list.get(i);
            }
            data = arr;
        }
        return true;
    }

    @Override
    public void clear() {
        size = 0;
        data = null;
    }

    @SuppressWarnings("unchecked")
    @Override
    public boolean contains(Object o) {
        if (size == 0) {
            return false;
        }
        if (size == 1) {
            return Objects.equals(data, o);
        }
        if (size <= 5) {
            Object[] arr = (Object[]) data;
            for (int i = 0; i < size; i++) {
                if (Objects.equals(arr[i], o)) {
                    return true;
                }
            }
            return false;
        }
        return ((List<E>) data).contains(o);
    }

    @SuppressWarnings("unchecked")
    @Override
    public int indexOf(Object o) {
        if (size == 0) {
            return -1;
        }
        if (size == 1) {
            return Objects.equals(data, o) ? 0 : -1;
        }
        if (size <= 5) {
            Object[] arr = (Object[]) data;
            for (int i = 0; i < size; i++) {
                if (Objects.equals(arr[i], o)) {
                    return i;
                }
            }
            return -1;
        }
        return ((List<E>) data).indexOf(o);
    }

    @SuppressWarnings("unchecked")
    @Override
    public int lastIndexOf(Object o) {
        if (size == 0) {
            return -1;
        }
        if (size == 1) {
            return Objects.equals(data, o) ? 0 : -1;
        }
        if (size <= 5) {
            Object[] arr = (Object[]) data;
            for (int i = size - 1; i >= 0; i--) {
                if (Objects.equals(arr[i], o)) {
                    return i;
                }
            }
            return -1;
        }
        return ((List<E>) data).lastIndexOf(o);
    }

}