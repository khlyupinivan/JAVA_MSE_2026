package ru.itmo;

import java.util.Map;
import java.util.TreeMap;

public class Trie {

    private static class Node {
        Map<Character, Node> children = new TreeMap<>();
        boolean terminal;
        int subtreeCount; // количество слов в поддереве (включая это, если terminal)
    }

    private final Node root = new Node();
    private int size;

    /**
     * Expected complexity: O(|element|).
     *
     * @return true if this set did not already contain the specified element.
     */
    public boolean add(String element) {
        if (element == null) {
            throw new IllegalArgumentException("element is null");
        }
        // В боре уже есть наш элемент
        if (contains(element)) {
            return false;
        }
        // Если его нет
        Node node = root;
        node.subtreeCount++;
        for (int i = 0; i < element.length(); i++) {
            char c = element.charAt(i);
            Node child = node.children.get(c);
            if (child == null) {
                child = new Node();
                node.children.put(c, child);
            }
            node = child;
            node.subtreeCount++;
        }
        node.terminal = true;
        size++;
        return true;
    }

    /**
     * Expected complexity: O(|element|).
     */
    public boolean contains(String element) {
        if (element == null) {
            throw new IllegalArgumentException("element is null");
        }
        Node node = root;
        // Двигаемся по дереву
        for (int i = 0; i < element.length(); i++) {
            char c = element.charAt(i);
            node = node.children.get(c);
            if (node == null) {
                return false;
            }
        }
        return node.terminal;
    }

    /**
     * Expected complexity: O(|element|).
     *
     * @return true if this set contained the specified element
     */
    public boolean remove(String element) {
        if (element == null) {
            throw new IllegalArgumentException("element is null");
        }
        // Нечего удалять
        if (!contains(element)) {
            return false;
        }
        Node node = root;
        node.subtreeCount--;
        // Не будем удалять вершины, даже если они не ведут к терминалам
        // Можно добавить удаление вершин, но для текущей реализации опустим
        for (int i = 0; i < element.length(); i++) {
            char c = element.charAt(i);
            node = node.children.get(c);
            node.subtreeCount--;
        }
        node.terminal = false;
        size--;
        return true;
    }

    /**
     * Expected complexity: O(1).
     */
    public int size() {
        return size;
    }

    /**
     * Expected complexity: O(|prefix|).
     */
    public int howManyStartsWithPrefix(String prefix) {
        if (prefix == null) {
            throw new IllegalArgumentException("prefix is null");
        }
        Node node = root;
        // Двигаемся по дереву
        for (int i = 0; i < prefix.length(); i++) {
            char c = prefix.charAt(i);
            node = node.children.get(c);
            if (node == null) {
                return 0;
            }
        }
        return node.subtreeCount;
    }

    /**
     * Get String in trie, next after [element] in k elements.
     *
     * @return found String or null
     */
    public String nextString(String element, int k) {
        if (element == null) {
            throw new IllegalArgumentException("element is null");
        }
        // Из условия такого быть не должно
        if (k < 0) {
            throw new IllegalArgumentException("k must be >= 0");
        }

        if (k == 0) {
            return contains(element) ? element : null;
        }

        int rank = rankOf(element);
        int targetRank;
        if (contains(element)) {
            // element уже в боре: его индекс = rank,
            // нужно слово через k позиций → rank + k
            targetRank = rank + k;
        } else {
            // element нет в боре: думаем, что он стоит на позиции rank
            // в расширенном списке, тогда позиция rank + k
            // соответствует индексу (rank + k - 1) среди реальных слов
            targetRank = rank + k - 1;
        }

        if (targetRank < 0 || targetRank >= size) {
            return null;
        }
        return kthString(targetRank);
    }

    // Вспомогательное для nextString

    /**
     * Количество строк в боре, которые строго меньше element
     * в лексикографическом порядке,
     * как будто element уже лежит в боре.
     */
    private int rankOf(String element) {
        int rank = 0;
        Node node = root;

        for (int i = 0; i < element.length(); i++) {
            char c = element.charAt(i);

            // все слова, начинающиеся с текущим префиксом + буква < c
            for (Map.Entry<Character, Node> entry : node.children.entrySet()) {
                char ch = entry.getKey();
                if (ch >= c) {
                    break;
                }
                rank += entry.getValue().subtreeCount;
            }

            // если текущий префикс сам является словом, он строго меньше
            if (node.terminal) {
                rank++;
            }

            Node next = node.children.get(c);
            if (next == null) {
                // дальше соответствующего пути нет:
                // текущий rank уже соответствует положению element между существующими
                return rank;
            }
            node = next;
        }

        // пройшли все символы; после этого:
        // - слова, которые являются префиксом, уже учтены
        // - элемент сам (если присутствует) должен быть > всех меньших,
        //   и хотим именно количество строго меньших, поэтому ничего не добавляем
        return rank;
    }

    /**
     * k‑я (0-based) строка в лексикографическом порядке.
     * Предусловие: 0 <= k < size.
     */
    private String kthString(int k) {
        StringBuilder builder = new StringBuilder();
        return kthStringDfs(root, k, builder);
    }

    private String kthStringDfs(Node node, int k, StringBuilder prefix) {
        if (node.terminal) {
            if (k == 0) {
                return prefix.toString();
            }
            k--;
        }

        for (Map.Entry<Character, Node> entry : node.children.entrySet()) {
            Node child = entry.getValue();
            int count = child.subtreeCount;
            if (k < count) {
                prefix.append(entry.getKey());
                String res = kthStringDfs(child, k, prefix);
                if (res != null) {
                    return res;
                }
                // не должно происходить, но на всякий случай
                prefix.deleteCharAt(prefix.length() - 1);
                return null;
            } else {
                k -= count;
            }
        }
        return null; // не должно случиться при корректном k
    }

}
