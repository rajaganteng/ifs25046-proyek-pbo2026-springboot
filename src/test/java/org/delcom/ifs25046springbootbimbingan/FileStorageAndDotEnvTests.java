package org.delcom.ifs25046springbootbimbingan;

import org.delcom.ifs25046springbootbimbingan.adapter.storage.FileStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageAndDotEnvTests {

    @TempDir
    Path tempDir;

    @Test
    void savesPngAndDeletesIt() throws Exception {
        FileStorage storage = new FileStorage(tempDir.resolve("uploads").toString());
        byte[] data = "fake-png".getBytes(StandardCharsets.UTF_8);
        String name = storage.save(new ByteArrayInputStream(data), "image/png", data.length);
        assertTrue(name.endsWith(".png"));
        assertTrue(Files.exists(storage.root().resolve(name)));
        storage.delete(name);
        assertFalse(Files.exists(storage.root().resolve(name)));
        storage.delete(null);
        storage.delete(" ");
    }

    @Test
    void rejectsUnsupportedTypeAndOversizeFiles() {
        FileStorage storage = new FileStorage(tempDir.toString());
        byte[] data = new byte[10];
        assertThrows(IllegalArgumentException.class,
                () -> storage.save(new ByteArrayInputStream(data), "application/pdf", data.length));
        assertThrows(IllegalArgumentException.class,
                () -> storage.save(new ByteArrayInputStream(data), "image/png", 6L * 1024 * 1024));
        assertThrows(IllegalArgumentException.class,
                () -> storage.save(null, "image/png", 10));
    }

    @Test
    void savesJpegWebpAndValidatesContent() throws Exception {
        FileStorage storage = new FileStorage(tempDir.resolve("formats").toString());
        byte[] one = new byte[]{1};
        assertTrue(storage.save(new ByteArrayInputStream(one), "IMAGE/JPEG", 1).endsWith(".jpg"));
        assertTrue(storage.save(new ByteArrayInputStream(one), "image/webp", 1).endsWith(".webp"));
        assertThrows(IllegalArgumentException.class,
                () -> storage.save(new ByteArrayInputStream(one), "image/png", 0));
        assertThrows(IllegalArgumentException.class,
                () -> storage.save(new ByteArrayInputStream(one), null, 1));
        assertThrows(IllegalArgumentException.class,
                () -> storage.save(new ByteArrayInputStream(new byte[0]), "image/png", 1));
        assertThrows(IllegalArgumentException.class,
                () -> storage.save(new ByteArrayInputStream(one), "image/png", 2));
        byte[] tooLarge = new byte[5 * 1024 * 1024 + 1];
        assertThrows(IllegalArgumentException.class,
                () -> storage.save(new ByteArrayInputStream(tooLarge), "image/png", 5L * 1024 * 1024));
    }

    @Test
    void constructorAndDeleteReportIoFailures() throws Exception {
        Path file = Files.createFile(tempDir.resolve("bukan-folder"));
        assertThrows(java.io.UncheckedIOException.class, () -> new FileStorage(file.toString()));

        FileStorage storage = new FileStorage(tempDir.resolve("gagal-hapus").toString());
        Files.createDirectories(storage.root().resolve("folder"));
        Files.writeString(storage.root().resolve("folder").resolve("isi.txt"), "x");
        assertThrows(java.io.UncheckedIOException.class, () -> storage.delete("folder"));

        FileStorage hilang = new FileStorage(tempDir.resolve("hilang").toString());
        Files.delete(hilang.root());
        Files.writeString(hilang.root(), "sekarang file");
        assertThrows(java.io.UncheckedIOException.class, () -> hilang.save(
                new ByteArrayInputStream(new byte[]{1}), "image/png", 1));
    }

    @Test
    void rejectsPathTraversalOnDelete() {
        FileStorage storage = new FileStorage(tempDir.resolve("u").toString());
        assertThrows(IllegalArgumentException.class, () -> storage.delete("../../etc/passwd"));
        assertThrows(IllegalArgumentException.class, () -> storage.delete("."));
    }

    @Test
    void dotEnvLoadsValuesWithoutOverridingEnvironment() throws Exception {
        Path env = tempDir.resolve(".env");
        Files.writeString(env, "# komentar\n\nDOTENV_TEST_KEY=\"nilai\"\nDOTENV_TEST_QUOTE='satu'\nbaris-rusak\n");
        DotEnv.load(env);
        assertEquals("nilai", System.getProperty("DOTENV_TEST_KEY"));
        assertEquals("satu", System.getProperty("DOTENV_TEST_QUOTE"));
        DotEnv.load(tempDir.resolve("tidak-ada.env"));
        DotEnv.applyLine("DOTENV_TEST_KEY=lain");
        assertEquals("nilai", System.getProperty("DOTENV_TEST_KEY"));
        DotEnv.applyLine("  =kosong-key");
        DotEnv.applyLine("DOTENV_TEST_SHORT=x");
        assertEquals("x", System.getProperty("DOTENV_TEST_SHORT"));
    }

    @Test
    void dotEnvCoversUnquotedEmptyAndEnvironmentBranches() throws Exception {
        DotEnv.load();
        DotEnv.applyLine("PATH=nilai-palsu");
        assertNull(System.getProperty("PATH"));
        DotEnv.applyLine("DOTENV_MISMATCH_DOUBLE=\"abc'");
        assertEquals("\"abc'", System.getProperty("DOTENV_MISMATCH_DOUBLE"));
        DotEnv.applyLine("DOTENV_MISMATCH_SINGLE='abc\"");
        assertEquals("'abc\"", System.getProperty("DOTENV_MISMATCH_SINGLE"));
        DotEnv.applyLine("DOTENV_EMPTY=");
        assertEquals("", System.getProperty("DOTENV_EMPTY"));
        DotEnv.applyLine("DOTENV_ONE=a");
        assertEquals("a", System.getProperty("DOTENV_ONE"));
    }
}
