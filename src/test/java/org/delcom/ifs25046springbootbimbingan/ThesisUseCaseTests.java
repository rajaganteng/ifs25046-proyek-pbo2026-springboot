package org.delcom.ifs25046springbootbimbingan;

import org.delcom.ifs25046springbootbimbingan.adapter.repository.InMemoryBimbinganRepository;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.InMemoryThesisRepository;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Bimbingan;
import org.delcom.ifs25046springbootbimbingan.domain.entity.BimbinganType;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Role;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Thesis;
import org.delcom.ifs25046springbootbimbingan.domain.entity.ThesisStatus;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25046springbootbimbingan.domain.exception.ValidationException;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IBimbinganRepository;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IThesisRepository;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ThesisUseCaseTests {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);
    private IThesisRepository theses;
    private IBimbinganRepository bimbingan;
    private ThesisUseCase useCase;
    private User owner;
    private User other;
    private User admin;

    @BeforeEach
    void setUp() {
        theses = new InMemoryThesisRepository();
        bimbingan = new InMemoryBimbinganRepository();
        useCase = new ThesisUseCase(theses, bimbingan);
        owner = TestFixtures.user(1, Role.USER);
        other = TestFixtures.user(2, Role.USER);
        admin = TestFixtures.user(3, Role.ADMIN);
    }

    private Thesis create(User user, int progress, int minProgress, LocalDate deadline) {
        return useCase.create(user, "  Sistem AI  ", "Kecerdasan Buatan", "Dr. Dosen", progress,
                minProgress, deadline, null);
    }

    @Test
    void createTrimsAndStartsInBimbinganStatus() {
        Thesis created = create(owner, 10, 30, TODAY);
        assertEquals("Sistem AI", created.title());
        assertEquals(ThesisStatus.BIMBINGAN, created.status());
        assertEquals(owner.getId(), created.userId());
    }

    @Test
    void adminCannotCreateThesis() {
        assertThrows(ValidationException.class, () -> create(admin, 0, 0, null));
    }

    @Test
    void createValidatesFields() {
        assertThrows(ValidationException.class, () -> useCase.create(owner, " ", "c", "s", 0, 0, null, null));
        assertThrows(ValidationException.class, () -> useCase.create(owner, "t", " ", "s", 0, 0, null, null));
        assertThrows(ValidationException.class, () -> useCase.create(owner, "t", "c", " ", 0, 0, null, null));
        assertThrows(ValidationException.class, () -> useCase.create(owner, "t", "c", "s", 101, 0, null, null));
        assertThrows(ValidationException.class, () -> useCase.create(owner, "t", "c", "s", 0, -1, null, null));
        assertThrows(ValidationException.class, () -> useCase.create(owner, null, "c", "s", 0, 0, null, null));
        assertThrows(ValidationException.class, () -> useCase.create(owner, "t", null, "s", 0, 0, null, null));
        assertThrows(ValidationException.class, () -> useCase.create(owner, "t", "c", null, 0, 0, null, null));
        assertThrows(ValidationException.class, () -> useCase.create(owner, "t", "c", "s", -1, 0, null, null));
        assertThrows(ValidationException.class, () -> useCase.create(owner, "t", "c", "s", 0, 101, null, null));
    }

    @Test
    void listForUserReturnsOnlyOwnThesesAdminSeesAll() {
        create(owner, 0, 0, null);
        create(other, 0, 0, null);
        assertEquals(1, useCase.listFor(owner, TODAY).size());
        assertEquals(2, useCase.listFor(admin, TODAY).size());
    }

    @Test
    void progressMustStayBetweenZeroAndHundred() {
        Thesis thesis = create(owner, 10, 0, null);
        useCase.updateProgress(owner, thesis.id(), 100);
        assertEquals(100, theses.findById(thesis.id()).orElseThrow().progress());
        assertThrows(ValidationException.class, () -> useCase.updateProgress(owner, thesis.id(), -1));
        assertThrows(ValidationException.class, () -> useCase.updateProgress(owner, thesis.id(), 101));
    }

    @Test
    void otherUserCannotModifyOrDeleteThesis() {
        Thesis thesis = create(owner, 10, 0, null);
        assertThrows(ValidationException.class, () -> useCase.updateProgress(other, thesis.id(), 50));
        assertThrows(ValidationException.class, () -> useCase.delete(other, thesis.id()));
        assertThrows(ValidationException.class, () -> useCase.update(other, thesis));
    }

    @Test
    void updateValidatesChangedFields() {
        Thesis thesis = create(owner, 10, 0, null);
        Thesis blank = new Thesis(thesis.id(), owner.getId(), " ", "Bidang", "Dosen", 10, 0,
                ThesisStatus.BIMBINGAN, null, null, LocalDateTime.now());
        assertThrows(ValidationException.class, () -> useCase.update(owner, blank));
    }

    @Test
    void updateKeepsOwnerAndTimestampsChange() {
        Thesis thesis = create(owner, 10, 0, null);
        Thesis changed = new Thesis(thesis.id(), 999, " Judul Baru ", "Bidang", "Dosen B", 55, 40,
                ThesisStatus.REVISI, TODAY, null, LocalDateTime.MIN);
        useCase.update(owner, changed);
        Thesis saved = theses.findById(thesis.id()).orElseThrow();
        assertEquals(owner.getId(), saved.userId());
        assertEquals("Judul Baru", saved.title());
        assertEquals(ThesisStatus.REVISI, saved.status());
        assertTrue(saved.updatedAt().isAfter(LocalDateTime.MIN));
    }

    @Test
    void deleteRemovesThesis() {
        Thesis thesis = create(owner, 0, 0, null);
        useCase.delete(owner, thesis.id());
        assertTrue(theses.findById(thesis.id()).isEmpty());
        assertThrows(EntityNotFoundException.class, () -> useCase.delete(owner, thesis.id()));
    }

    @Test
    void summaryCountsCardsLikeInventoryDashboard() {
        Thesis behind = create(owner, 10, 50, TODAY.plusDays(5));
        create(owner, 80, 50, TODAY.plusDays(90));
        bimbingan.save(new Bimbingan(0, behind.id(), owner.getId(), BimbinganType.DARING, 60,
                "catatan", null, LocalDateTime.now()));
        Thesis foreign = create(other, 0, 0, null);
        bimbingan.save(new Bimbingan(0, foreign.id(), other.getId(), BimbinganType.DARING, 60,
                "catatan orang lain", null, LocalDateTime.now()));
        ThesisUseCase.Summary summary = useCase.summary(owner, TODAY);
        assertEquals(2, summary.totalTheses());
        assertEquals(1, summary.totalSessions());
        assertEquals(1, summary.behindTarget());
        assertEquals(1, summary.nearDeadline());
    }
}
