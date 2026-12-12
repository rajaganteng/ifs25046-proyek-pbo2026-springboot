package org.delcom.ifs25046springbootbimbingan;

import org.delcom.ifs25046springbootbimbingan.adapter.repository.JdbcBimbinganRepository;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.JdbcRevisionTaskRepository;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.JdbcThesisRepository;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.SchemaInitializer;
import org.delcom.ifs25046springbootbimbingan.domain.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.lang.reflect.Proxy;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Menguji SQL nyata terhadap H2 mode PostgreSQL (dapat diarahkan ke PostgreSQL via TEST_DB_URL). */
class JdbcRepositoryTests {
    private DataSource dataSource;
    private JdbcUserRepository users;
    private JdbcThesisRepository theses;
    private JdbcBimbinganRepository bimbingan;
    private JdbcRevisionTaskRepository tasks;

    @BeforeEach
    void setUp() {
        String url = System.getProperty("TEST_DB_URL",
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
        dataSource = driverManagerDataSource(url,
                System.getProperty("TEST_DB_USER", "sa"), System.getProperty("TEST_DB_PASSWORD", ""));
        SchemaInitializer.initialize(dataSource);
        SchemaInitializer.initialize(dataSource); // idempoten: boleh dipanggil berulang
        users = new JdbcUserRepository(dataSource);
        theses = new JdbcThesisRepository(dataSource);
        bimbingan = new JdbcBimbinganRepository(dataSource);
        tasks = new JdbcRevisionTaskRepository(dataSource);
    }

    /** DataSource sederhana berbasis DriverManager: sama untuk H2 maupun PostgreSQL. */
    static DataSource driverManagerDataSource(String url, String user, String password) {
        return (DataSource) Proxy.newProxyInstance(DataSource.class.getClassLoader(),
                new Class<?>[]{DataSource.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getConnection")) {
                        return args == null
                                ? DriverManager.getConnection(url, user, password)
                                : DriverManager.getConnection(url, (String) args[0], (String) args[1]);
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
    }

    private User student() {
        return users.saveNew("u" + UUID.randomUUID(), "hash", "Mahasiswa", Role.USER);
    }

    @Test
    void userCrudAndLookup() {
        User user = student();
        assertTrue(users.findByUsername(user.getUsername()).isPresent());
        assertTrue(users.findById(user.getId()).isPresent());
        assertEquals(Role.USER, users.findById(user.getId()).orElseThrow().getRole());
        user.changeFullName("Nama Baru");
        user.changePhotoPath("foto.png");
        users.update(user);
        User reloaded = users.findById(user.getId()).orElseThrow();
        assertEquals("Nama Baru", reloaded.getFullName());
        assertEquals("foto.png", reloaded.getPhotoPath());
        assertTrue(users.findAll().stream().anyMatch(u -> u.getId() == user.getId()));
        assertFalse(users.findBy(u -> u.getId() == user.getId()).isEmpty());
        assertEquals(1, users.findBy(u -> u.getId() == user.getId()).size());
        assertTrue(users.deleteById(user.getId()));
        assertFalse(users.deleteById(user.getId()));
        assertTrue(users.findByUsername("tidak-ada-" + UUID.randomUUID()).isEmpty());
        assertTrue(users.findById(-1).isEmpty());
        assertNotNull(users.save(new User(0, "x" + UUID.randomUUID(), "h", "X", Role.ADMIN, null)));
    }

    @Test
    void thesisSaveUpdateAndDeleteWithNullableColumns() {
        User owner = student();
        Thesis saved = theses.save(new Thesis(0, owner.getId(), "Judul", "AI", "Dosen", 20, 40,
                ThesisStatus.BIMBINGAN, null, null, LocalDateTime.now()));
        assertTrue(saved.id() > 0);
        assertNull(saved.deadline());
        assertTrue(saved.isBehindTarget());

        theses.update(new Thesis(saved.id(), owner.getId(), "Judul Baru", "AI", "Dosen", 90, 40,
                ThesisStatus.SIDANG, LocalDate.of(2027, 1, 15), "cover.png", LocalDateTime.now()));
        Thesis updated = theses.findById(saved.id()).orElseThrow();
        assertEquals("Judul Baru", updated.title());
        assertEquals(ThesisStatus.SIDANG, updated.status());
        assertEquals(LocalDate.of(2027, 1, 15), updated.deadline());
        assertEquals("cover.png", updated.coverPath());
        assertFalse(theses.findBy(t -> t.userId() == owner.getId()).isEmpty());
        assertFalse(theses.findAll().isEmpty());

        assertFalse(theses.deleteById(-1));
        assertTrue(theses.deleteById(saved.id()));
        assertTrue(theses.findById(saved.id()).isEmpty());
    }

    @Test
    void bimbinganAndTasksPersistAcrossReads() {
        User owner = student();
        Thesis thesis = theses.save(new Thesis(0, owner.getId(), "Judul", "AI", "Dosen", 0, 0,
                ThesisStatus.BIMBINGAN, null, null, LocalDateTime.now()));

        Bimbingan item = bimbingan.save(new Bimbingan(0, thesis.id(), owner.getId(), BimbinganType.DARING,
                45, "Revisi bab 1", "bukti.png", LocalDateTime.now()));
        assertEquals(BimbinganType.DARING, bimbingan.findById(item.id()).orElseThrow().type());
        assertEquals(1, bimbingan.findBy(b -> b.thesisId() == thesis.id()).size());
        bimbingan.update(new Bimbingan(item.id(), thesis.id(), owner.getId(), BimbinganType.TATAP_MUKA,
                60, "Catatan baru", null, item.createdAt()));
        assertEquals("Catatan baru", bimbingan.findById(item.id()).orElseThrow().note());
        assertFalse(bimbingan.deleteById(-1));
        assertTrue(bimbingan.deleteById(item.id()));
        assertTrue(bimbingan.findAll().stream().noneMatch(b -> b.id() == item.id()));

        RevisionTask task = tasks.save(new RevisionTask(0, thesis.id(), "Tambah referensi", TaskSource.AI,
                false, LocalDateTime.now()));
        tasks.update(new RevisionTask(task.id(), thesis.id(), task.title(), TaskSource.AI, true, task.createdAt()));
        assertTrue(tasks.findById(task.id()).orElseThrow().done());
        assertEquals(1, tasks.findBy(t -> t.thesisId() == thesis.id()).size());
        assertFalse(tasks.deleteById(-1));
        assertTrue(tasks.deleteById(task.id()));
        assertTrue(tasks.findAll().stream().noneMatch(t -> t.id() == task.id()));
    }

    @Test
    void deletingThesisCascadesToChildren() {
        User owner = student();
        Thesis thesis = theses.save(new Thesis(0, owner.getId(), "Judul", "AI", "Dosen", 0, 0,
                ThesisStatus.BIMBINGAN, null, null, LocalDateTime.now()));
        bimbingan.save(new Bimbingan(0, thesis.id(), owner.getId(), BimbinganType.DARING, 30, "x", null,
                LocalDateTime.now()));
        tasks.save(new RevisionTask(0, thesis.id(), "t", TaskSource.MANUAL, false, LocalDateTime.now()));
        theses.deleteById(thesis.id());
        assertTrue(bimbingan.findBy(b -> b.thesisId() == thesis.id()).isEmpty());
        assertTrue(tasks.findBy(t -> t.thesisId() == thesis.id()).isEmpty());
    }

    @Test
    void schemaInitializerReportsReadableErrorOnBrokenConnection() {
        DataSource broken = driverManagerDataSource("jdbc:postgresql://127.0.0.1:1/tidak-ada", "x", "y");
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> SchemaInitializer.initialize(broken));
        assertTrue(ex.getMessage().contains("PostgreSQL"));
    }
}
