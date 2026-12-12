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
import org.delcom.ifs25046springbootbimbingan.usecase.BimbinganUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class BimbinganUseCaseTests {
    private IBimbinganRepository repo;
    private ThesisUseCase thesisUseCase;
    private BimbinganUseCase useCase;
    private User student;
    private User other;
    private User admin;
    private int thesisId;

    @BeforeEach
    void setUp() {
        IThesisRepository theses = new InMemoryThesisRepository();
        repo = new InMemoryBimbinganRepository();
        thesisUseCase = new ThesisUseCase(theses, repo);
        useCase = new BimbinganUseCase(repo, thesisUseCase);
        student = TestFixtures.user(1, Role.USER);
        other = TestFixtures.user(2, Role.USER);
        admin = TestFixtures.user(3, Role.ADMIN);
        thesisId = thesisUseCase.create(student, "Judul", "Bidang", "Dosen", 0, 0, null, null).id();
    }

    @Test
    void recordSavesSessionForOwnThesis() {
        Bimbingan item = useCase.record(student, thesisId, BimbinganType.TATAP_MUKA, 45, "  Revisi bab 2  ", null);
        assertEquals("Revisi bab 2", item.note());
        assertEquals(student.getId(), item.userId());
        assertEquals(1, useCase.listForThesis(student, thesisId).size());
    }

    @Test
    void recordValidatesDurationTypeAndNote() {
        assertThrows(ValidationException.class,
                () -> useCase.record(student, thesisId, BimbinganType.DARING, 0, "x", null));
        assertThrows(ValidationException.class,
                () -> useCase.record(student, thesisId, null, 30, "x", null));
        assertThrows(ValidationException.class,
                () -> useCase.record(student, thesisId, BimbinganType.DARING, 30, " ", null));
        assertThrows(ValidationException.class,
                () -> useCase.record(student, thesisId, BimbinganType.DARING, 30, null, null));
    }

    @Test
    void recordRejectsForeignThesis() {
        assertThrows(ValidationException.class,
                () -> useCase.record(other, thesisId, BimbinganType.DARING, 30, "x", null));
    }

    @Test
    void adminReadsButCannotDeleteOthersSessions() {
        Bimbingan item = useCase.record(student, thesisId, BimbinganType.DARING, 30, "catatan", null);
        assertEquals(1, useCase.listForThesis(admin, thesisId).size());
        assertEquals(1, useCase.listForUser(admin, student.getId()).size());
        assertThrows(ValidationException.class, () -> useCase.listForUser(student, student.getId()));
        assertThrows(ValidationException.class, () -> useCase.delete(admin, item.id()));
    }

    @Test
    void adminFiltersSessionsByThesisAndUser() {
        int otherThesisId = thesisUseCase.create(student, "Judul Lain", "Bidang", "Dosen", 0, 0, null, null).id();
        useCase.record(student, otherThesisId, BimbinganType.DARING, 30, "catatan lain", null);
        assertTrue(useCase.listForThesis(admin, thesisId).isEmpty());
        assertEquals(1, useCase.listForUser(admin, student.getId()).size());
        assertTrue(useCase.listForUser(admin, 99).isEmpty());
    }

    @Test
    void ownerCanDeleteSession() {
        Bimbingan item = useCase.record(student, thesisId, BimbinganType.DARING, 30, "catatan", null);
        useCase.delete(student, item.id());
        assertTrue(repo.findById(item.id()).isEmpty());
        assertThrows(EntityNotFoundException.class, () -> useCase.delete(student, 999));
    }

    @Test
    void listForThesisRejectsOtherStudent() {
        assertThrows(ValidationException.class, () -> useCase.listForThesis(other, thesisId));
    }

    @Test
    void createdAtIsSet() {
        Bimbingan item = useCase.record(student, thesisId, BimbinganType.TATAP_MUKA, 10, "x", "bukti.png");
        assertTrue(item.createdAt().isBefore(LocalDateTime.now().plusSeconds(1)));
        assertEquals("bukti.png", item.proofPath());
    }
}
