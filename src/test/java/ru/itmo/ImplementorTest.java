package ru.itmo;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;

import static org.junit.jupiter.api.Assertions.*;

public class ImplementorTest {

    @TempDir
    Path tempDir;

    Implementor implementor;

    static final String TEST_CLASSES = "target/test-classes";

    @BeforeEach
    void setUp() {
        implementor = new Implementor(tempDir.toString());
    }

    // implementFromDirectory

    @Test
    void testSimpleInterface() throws Exception {
        String fullName = implementor.implementFromDirectory(
                TEST_CLASSES, "ru.itmo.SimpleInterface");

        assertEquals("ru.itmo.SimpleInterfaceImpl", fullName);

        Path file = tempDir.resolve("ru/itmo/SimpleInterfaceImpl.java");
        assertTrue(Files.exists(file));

        String src = Files.readString(file);
        assertTrue(src.contains("public int compute"));
        assertTrue(src.contains("return 0"));
        assertTrue(src.contains("public String describe"));
        assertTrue(src.contains("return null"));
    }

    @Test
    void testBooleanReturn() throws Exception {
        String fullName = implementor.implementFromDirectory(
                TEST_CLASSES, "ru.itmo.BoolInterface");

        assertEquals("ru.itmo.BoolInterfaceImpl", fullName);

        Path file = tempDir.resolve("ru/itmo/BoolInterfaceImpl.java");
        assertTrue(Files.exists(file));

        String src = Files.readString(file);
        assertTrue(src.contains("return false"));
    }

    @Test
    void testCheckedExceptionPropagated() throws Exception {
        implementor.implementFromDirectory(TEST_CLASSES, "ru.itmo.Risky");

        Path file = tempDir.resolve("ru/itmo/RiskyImpl.java");
        assertTrue(Files.exists(file));

        String src = Files.readString(file);
        assertTrue(src.contains("throws Exception"));
    }

    @Test
    void testDeduplication() throws Exception {
        implementor.implementFromDirectory(TEST_CLASSES, "ru.itmo.AB");

        Path file = tempDir.resolve("ru/itmo/ABImpl.java");
        assertTrue(Files.exists(file));

        String src = Files.readString(file);

        int count = 0, idx = 0;
        while ((idx = src.indexOf("public String getValue", idx)) != -1) {
            count++;
            idx++;
        }
        assertEquals(1, count);
    }

    @Test
    void testAbstractClass() throws Exception {
        implementor.implementFromDirectory(TEST_CLASSES, "ru.itmo.AbstractBase");

        Path file = tempDir.resolve("ru/itmo/AbstractBaseImpl.java");
        assertTrue(Files.exists(file));

        String src = Files.readString(file);
        assertTrue(src.contains("extends AbstractBase"));
        assertTrue(src.contains("super(arg0)"));
        assertTrue(src.contains("public String greet"));
        assertTrue(src.contains("return null"));
    }

    @Test
    void testPrivateConstructorThrows() {
        assertThrows(ImplementorException.class, () -> implementor.implementFromDirectory(
                TEST_CLASSES, "ru.itmo.NoAccessConstructor"));
    }

    @Test
    void testConcreteClassThrows() {
        assertThrows(ImplementorException.class,
                () -> implementor.implementFromDirectory(TEST_CLASSES, "java.lang.String"));
    }

    // implementFromStandardLibrary

    @Test
    void testCloseable() throws Exception {
        String fullName = implementor.implementFromStandardLibrary("java.io.Closeable");

        assertEquals("CloseableImpl", fullName);

        Path file = tempDir.resolve("CloseableImpl.java");
        assertTrue(Files.exists(file));

        String src = Files.readString(file);
        assertFalse(src.startsWith("package"));
        assertTrue(src.contains("public void close"));
    }

    @Test
    void testComparable() throws Exception {
        String fullName = implementor.implementFromStandardLibrary("java.lang.Comparable");

        assertEquals("ComparableImpl", fullName);

        Path file = tempDir.resolve("ComparableImpl.java");
        assertTrue(Files.exists(file));

        String src = Files.readString(file);
        assertTrue(src.contains("public int compareTo"));
        assertTrue(src.contains("return 0"));
    }

    @Test
    void testClassNotFoundThrows() {
        assertThrows(ImplementorException.class,
                () -> implementor.implementFromStandardLibrary("java.lang.NoSuchClass"));
    }
}