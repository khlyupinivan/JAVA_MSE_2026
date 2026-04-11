package ru.itmo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class TrieTest {

	@Test
	public void test6() {
		Trie trie = new Trie();
		trie.add("AA");
		trie.add("AB");
		assertEquals("AA", trie.nextString("A", 1));
		assertEquals("AB", trie.nextString("AB", 0));
	}

	@Test
    public void testEmptyTrie() {
        Trie trie = new Trie();
        assertEquals(0, trie.size());
        assertFalse(trie.contains("a"));
        assertEquals(0, trie.howManyStartsWithPrefix(""));
        assertNull(trie.nextString("a", 0));
    }

    @Test
    public void testAddAndContains() {
        Trie trie = new Trie();

        assertTrue(trie.add("apple"));
        assertTrue(trie.add("app"));
        assertTrue(trie.add("banana"));
        assertFalse(trie.add("apple")); // дубль

        assertEquals(3, trie.size());
        assertTrue(trie.contains("apple"));
        assertTrue(trie.contains("app"));
        assertTrue(trie.contains("banana"));
        assertFalse(trie.contains("ap"));
        assertFalse(trie.contains("banan"));
    }

    @Test
    public void testRemove() {
        Trie trie = new Trie();
        trie.add("app");
        trie.add("apple");
        trie.add("banana");

        assertTrue(trie.remove("apple"));
        assertFalse(trie.contains("apple"));
        assertTrue(trie.contains("app"));
        assertEquals(2, trie.size());

        assertFalse(trie.remove("apple")); // уже удалено
        assertTrue(trie.remove("app"));
        assertEquals(1, trie.size());

        assertTrue(trie.contains("banana"));
        assertTrue(trie.remove("banana"));
        assertEquals(0, trie.size());
    }

	@Test
    public void testAddContainsSizeRemove() {
        Trie trie = new Trie();

        assertTrue(trie.add("AA"));
        assertTrue(trie.add("AB"));
        assertFalse(trie.add("AA"));
        assertEquals(2, trie.size());
        assertTrue(trie.contains("AA"));
        assertTrue(trie.contains("AB"));
        assertFalse(trie.contains("A"));

        assertTrue(trie.remove("AA"));
        assertFalse(trie.contains("AA"));
        assertEquals(1, trie.size());
        assertFalse(trie.remove("AA"));
    }

    @Test
    public void testHowManyStartsWithPrefix() {
        Trie trie = new Trie();
        trie.add("AA");
        trie.add("AB");
        trie.add("BA");

        assertEquals(2, trie.howManyStartsWithPrefix("A"));
        assertEquals(1, trie.howManyStartsWithPrefix("AA"));
        assertEquals(1, trie.howManyStartsWithPrefix("B"));
        assertEquals(0, trie.howManyStartsWithPrefix("C"));
        assertEquals(3, trie.howManyStartsWithPrefix(""));
    }

    @Test
    public void testNextStringBasic() {
        Trie trie = new Trie();
        trie.add("AA");
        trie.add("AB");

        // исходный тест
        assertEquals("AA", trie.nextString("A", 1));
        assertEquals("AB", trie.nextString("AB", 0));

        // дополнительные проверки
        assertEquals("AB", trie.nextString("AA", 1));
        assertNull(trie.nextString("AA", 2));
    }

    @Test
    public void testNextStringMoreCases() {
        Trie trie = new Trie();
        trie.add("app");
        trie.add("apple");
        trie.add("banana");
        trie.add("cat");

        // element есть
        assertEquals("apple", trie.nextString("app", 1));
        assertEquals("banana", trie.nextString("app", 2));
        assertEquals("cat", trie.nextString("app", 3));
        assertNull(trie.nextString("app", 4));

        // element нет, "между"
        assertEquals("app", trie.nextString("A", 1));
        assertEquals("apple", trie.nextString("A", 2));

        // element до всех
        assertEquals("app", trie.nextString("0", 1));

        // element после всех
        assertNull(trie.nextString("zzz", 1));
    }

    @Test
    public void testArguments() {
        Trie trie = new Trie();

        assertThrows(IllegalArgumentException.class, () -> trie.add(null));
        assertThrows(IllegalArgumentException.class, () -> trie.contains(null));
        assertThrows(IllegalArgumentException.class, () -> trie.remove(null));
        assertThrows(IllegalArgumentException.class,
                () -> trie.howManyStartsWithPrefix(null));
        assertThrows(IllegalArgumentException.class,
                () -> trie.nextString(null, 1));
        assertThrows(IllegalArgumentException.class,
                () -> trie.nextString("a", -1));
    }
}
