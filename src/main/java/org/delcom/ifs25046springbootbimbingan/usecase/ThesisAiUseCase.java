package org.delcom.ifs25046springbootbimbingan.usecase;

import org.delcom.ifs25046springbootbimbingan.domain.entity.AiSuggestion;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Bimbingan;
import org.delcom.ifs25046springbootbimbingan.domain.entity.RevisionTask;
import org.delcom.ifs25046springbootbimbingan.domain.entity.TaskSource;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Thesis;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.exception.ValidationException;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IBimbinganRepository;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IRevisionTaskRepository;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IThesisAiService;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** Alur AI: prompt + konteks TA -> saran (preview) -> terapkan ke checklist revisi. */
public class ThesisAiUseCase {
    private static final int MAX_HISTORY = 5;

    private final IThesisAiService aiService;
    private final IRevisionTaskRepository taskRepository;
    private final IBimbinganRepository bimbinganRepository;
    private final ThesisUseCase thesisUseCase;

    public ThesisAiUseCase(IThesisAiService aiService, IRevisionTaskRepository taskRepository,
                           IBimbinganRepository bimbinganRepository, ThesisUseCase thesisUseCase) {
        this.aiService = aiService;
        this.taskRepository = taskRepository;
        this.bimbinganRepository = bimbinganRepository;
        this.thesisUseCase = thesisUseCase;
    }

    /** Menghasilkan saran revisi untuk TA milik user; belum disimpan. */
    public List<AiSuggestion> generateSuggestions(User user, int thesisId, String prompt) {
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Prompt tidak boleh kosong");
        }
        Thesis thesis = thesisUseCase.findOwned(user, thesisId);
        List<AiSuggestion> valid = aiService.generateSuggestions(buildPrompt(thesis, prompt.trim())).stream()
                .filter(item -> item != null && !item.title().isBlank() && item.suggestedDays() > 0)
                .toList();
        if (valid.isEmpty()) {
            throw new ValidationException("AI tidak menghasilkan saran yang valid");
        }
        return List.copyOf(valid);
    }

    /** Menyusun prompt dengan konteks tugas akhir dan beberapa catatan bimbingan terakhir. */
    String buildPrompt(Thesis thesis, String request) {
        StringBuilder text = new StringBuilder()
                .append("Judul: ").append(thesis.title()).append('\n')
                .append("Bidang: ").append(thesis.category()).append('\n')
                .append("Dosen pembimbing: ").append(thesis.supervisor()).append('\n')
                .append("Progres: ").append(thesis.progress()).append("% (target minimal ")
                .append(thesis.minProgress()).append("%)\n");
        if (thesis.deadline() != null) {
            text.append("Tenggat: ").append(thesis.deadline()).append('\n');
        }
        List<Bimbingan> history = bimbinganRepository.findBy(item -> item.thesisId() == thesis.id()).stream()
                .sorted(Comparator.comparing(Bimbingan::createdAt).reversed())
                .limit(MAX_HISTORY)
                .toList();
        if (!history.isEmpty()) {
            text.append("Catatan bimbingan terakhir:\n");
            history.forEach(item -> text.append("- ").append(item.note()).append('\n'));
        }
        return text.append("\nPermintaan mahasiswa:\n").append(request).toString();
    }

    /** Menerapkan saran yang sudah dipreview pengguna ke checklist revisi. */
    public List<RevisionTask> apply(User user, int thesisId, List<AiSuggestion> suggestions) {
        thesisUseCase.findOwned(user, thesisId);
        if (suggestions == null || suggestions.isEmpty()) {
            throw new ValidationException("Pilih saran AI yang akan diterapkan");
        }
        return suggestions.stream().map(item -> taskRepository.save(new RevisionTask(0, thesisId,
                item.category() + ": " + item.title(), TaskSource.AI, false, LocalDateTime.now()))).toList();
    }
}
