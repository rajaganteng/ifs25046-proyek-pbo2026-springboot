package org.delcom.ifs25046springbootbimbingan;

import org.delcom.ifs25046springbootbimbingan.adapter.presenter.ThesisPresenter;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.InMemoryRepository;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.InMemoryUserRepository;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Bimbingan;
import org.delcom.ifs25046springbootbimbingan.domain.entity.BimbinganType;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Role;
import org.delcom.ifs25046springbootbimbingan.domain.entity.ThesisStatus;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisUseCase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PresenterAndRepositoryTests {

    @Test
    void presenterFormatsLabelsAndDates() {
        var presenter = new ThesisPresenter();
        assertEquals("Selesai", presenter.statusLabel(ThesisStatus.SELESAI));
        assertEquals("45%", presenter.progressLabel(45));
        assertEquals("-", presenter.deadlineLabel(null));
        assertEquals("12 Mar 2027", presenter.deadlineLabel(LocalDate.of(2027, 3, 12)));
        assertEquals("01 Jan 2027 08:05", presenter.dateTimeLabel(LocalDateTime.of(2027, 1, 1, 8, 5)));
        var item = new Bimbingan(1, 1, 1, BimbinganType.DARING, 60, "x", null, LocalDateTime.now());
        assertEquals("Daring · 60 menit", presenter.bimbinganLabel(item));
    }

    @Test
    void presenterBuildsSummaryCards() {
        var cards = new ThesisPresenter().summaryCards(new ThesisUseCase.Summary(2, 5, 1, 1));
        assertEquals(4, cards.size());
        assertTrue(cards.get(0).endsWith("2"));
        assertTrue(cards.get(1).endsWith("5"));
    }

    @Test
    void inMemoryRepositoryCrudAndUsernameLookup() {
        var users = new InMemoryUserRepository();
        var saved = users.saveNew("budi", "h", "Budi", Role.USER);
        assertTrue(saved.getId() > 0);
        assertTrue(users.findByUsername("budi").isPresent());
        assertTrue(users.findByUsername("nope").isEmpty());
        saved.changeFullName("Budi Baru");
        users.update(saved);
        assertEquals("Budi Baru", users.findById(saved.getId()).orElseThrow().getFullName());
        assertEquals(1, users.findAll().size());
        assertTrue(users.deleteById(saved.getId()));
        assertFalse(users.deleteById(saved.getId()));
        assertThrows(Exception.class, () -> users.update(saved));
    }

    @Test
    void genericRepositoryFindByPredicate() {
        var repo = new InMemoryRepository<String>(s -> s.length(), (s, id) -> s);
        repo.save("a");
        assertEquals(1, repo.findBy(s -> s.startsWith("a")).size());
    }
}
