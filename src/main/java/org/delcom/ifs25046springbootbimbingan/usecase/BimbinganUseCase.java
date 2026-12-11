package org.delcom.ifs25046springbootbimbingan.usecase;

import org.delcom.ifs25046springbootbimbingan.domain.entity.Bimbingan;
import org.delcom.ifs25046springbootbimbingan.domain.entity.BimbinganType;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25046springbootbimbingan.domain.exception.ValidationException;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IBimbinganRepository;

import java.time.LocalDateTime;
import java.util.List;

public class BimbinganUseCase {
    private final IBimbinganRepository bimbinganRepository;
    private final ThesisUseCase thesisUseCase;

    public BimbinganUseCase(IBimbinganRepository bimbinganRepository, ThesisUseCase thesisUseCase) {
        this.bimbinganRepository = bimbinganRepository;
        this.thesisUseCase = thesisUseCase;
    }

    public Bimbingan record(User user, int thesisId, BimbinganType type, int durationMinutes,
                            String note, String proofPath) {
        thesisUseCase.findOwned(user, thesisId);
        if (type == null) {
            throw new ValidationException("Jenis bimbingan harus dipilih");
        }
        if (durationMinutes <= 0) {
            throw new ValidationException("Durasi harus lebih besar dari nol");
        }
        if (note == null || note.isBlank()) {
            throw new ValidationException("Catatan bimbingan tidak boleh kosong");
        }
        return bimbinganRepository.save(new Bimbingan(0, thesisId, user.getId(), type,
                durationMinutes, note.trim(), proofPath, LocalDateTime.now()));
    }

    /** Riwayat bimbingan satu TA: pemilik atau ADMIN (read-only). */
    public List<Bimbingan> listForThesis(User user, int thesisId) {
        if (!user.isAdmin()) {
            thesisUseCase.findOwned(user, thesisId);
        }
        return bimbinganRepository.findBy(item -> item.thesisId() == thesisId);
    }

    /** Pemantauan ADMIN: seluruh bimbingan milik satu user (read-only). */
    public List<Bimbingan> listForUser(User admin, int userId) {
        if (!admin.isAdmin()) {
            throw new ValidationException("Hanya administrator yang dapat melihat catatan pengguna lain");
        }
        return bimbinganRepository.findBy(item -> item.userId() == userId);
    }

    public void delete(User user, int id) {
        Bimbingan item = bimbinganRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(id));
        if (item.userId() != user.getId()) {
            throw new ValidationException("Catatan bimbingan ini bukan milik Anda");
        }
        bimbinganRepository.deleteById(id);
    }
}
