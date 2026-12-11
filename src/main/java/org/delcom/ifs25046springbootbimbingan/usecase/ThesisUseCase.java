package org.delcom.ifs25046springbootbimbingan.usecase;

import org.delcom.ifs25046springbootbimbingan.domain.entity.Bimbingan;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Thesis;
import org.delcom.ifs25046springbootbimbingan.domain.entity.ThesisStatus;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25046springbootbimbingan.domain.exception.ValidationException;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IBimbinganRepository;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IThesisRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ThesisUseCase {
    private final IThesisRepository thesisRepository;
    private final IBimbinganRepository bimbinganRepository;

    public ThesisUseCase(IThesisRepository thesisRepository, IBimbinganRepository bimbinganRepository) {
        this.thesisRepository = thesisRepository;
        this.bimbinganRepository = bimbinganRepository;
    }

    /** Ringkasan kartu dashboard (padanan kartu stok). */
    public record Summary(int totalTheses, int totalSessions, int behindTarget, int nearDeadline) {
    }

    /** USER melihat TA miliknya; ADMIN melihat semua TA secara read-only. */
    public List<Thesis> listFor(User user, LocalDate today) {
        return thesisRepository.findAll().stream()
                .filter(thesis -> user.isAdmin() || thesis.userId() == user.getId())
                .sorted((a, b) -> b.updatedAt().compareTo(a.updatedAt()))
                .toList();
    }

    public Summary summary(User user, LocalDate today) {
        List<Thesis> theses = listFor(user, today);
        int sessions = (int) bimbinganRepository.findAll().stream()
                .filter(item -> theses.stream().anyMatch(t -> t.id() == item.thesisId()))
                .count();
        return new Summary(
                theses.size(),
                sessions,
                (int) theses.stream().filter(Thesis::isBehindTarget).count(),
                (int) theses.stream().filter(t -> t.isNearDeadline(today)).count());
    }

    public Thesis create(User owner, String title, String category, String supervisor,
                         int progress, int minProgress, LocalDate deadline, String coverPath) {
        requireOwner(owner);
        validate(title, category, supervisor, progress, minProgress);
        return thesisRepository.save(new Thesis(0, owner.getId(), title.trim(), category.trim(),
                supervisor.trim(), progress, minProgress, ThesisStatus.BIMBINGAN, deadline, coverPath,
                LocalDateTime.now()));
    }

    public void update(User owner, Thesis changed) {
        Thesis existing = findOwned(owner, changed.id());
        validate(changed.title(), changed.category(), changed.supervisor(),
                changed.progress(), changed.minProgress());
        thesisRepository.update(new Thesis(existing.id(), existing.userId(), changed.title().trim(),
                changed.category().trim(), changed.supervisor().trim(), changed.progress(),
                changed.minProgress(), changed.status(), changed.deadline(), changed.coverPath(),
                LocalDateTime.now()));
    }

    /** Padanan "stok tidak boleh negatif": progres harus 0..100. */
    public void updateProgress(User owner, int thesisId, int progress) {
        Thesis existing = findOwned(owner, thesisId);
        if (progress < 0 || progress > 100) {
            throw new ValidationException("Progres harus antara 0 dan 100");
        }
        thesisRepository.update(new Thesis(existing.id(), existing.userId(), existing.title(),
                existing.category(), existing.supervisor(), progress, existing.minProgress(),
                existing.status(), existing.deadline(), existing.coverPath(), LocalDateTime.now()));
    }

    public void delete(User owner, int thesisId) {
        findOwned(owner, thesisId);
        thesisRepository.deleteById(thesisId);
    }

    public Thesis findOwned(User user, int thesisId) {
        Thesis thesis = thesisRepository.findById(thesisId)
                .orElseThrow(() -> new EntityNotFoundException(thesisId));
        if (thesis.userId() != user.getId()) {
            throw new ValidationException("Tugas akhir ini bukan milik Anda");
        }
        return thesis;
    }

    private static void requireOwner(User user) {
        if (user.isAdmin()) {
            throw new ValidationException("Administrator tidak mengajukan tugas akhir");
        }
    }

    private static void validate(String title, String category, String supervisor,
                                 int progress, int minProgress) {
        if (title == null || title.isBlank()) {
            throw new ValidationException("Judul tugas akhir tidak boleh kosong");
        }
        if (category == null || category.isBlank()) {
            throw new ValidationException("Bidang / kategori tidak boleh kosong");
        }
        if (supervisor == null || supervisor.isBlank()) {
            throw new ValidationException("Dosen pembimbing tidak boleh kosong");
        }
        if (progress < 0 || progress > 100 || minProgress < 0 || minProgress > 100) {
            throw new ValidationException("Progres dan target minimal harus antara 0 dan 100");
        }
    }
}
