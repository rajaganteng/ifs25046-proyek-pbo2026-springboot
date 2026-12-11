package org.delcom.ifs25046springbootbimbingan;

import org.delcom.ifs25046springbootbimbingan.adapter.ai.InMemoryThesisAiService;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.InMemoryBimbinganRepository;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.InMemoryRevisionTaskRepository;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.InMemoryThesisRepository;
import org.delcom.ifs25046springbootbimbingan.domain.entity.AiSuggestion;
import org.delcom.ifs25046springbootbimbingan.domain.entity.RevisionTask;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Role;
import org.delcom.ifs25046springbootbimbingan.domain.entity.TaskSource;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Thesis;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25046springbootbimbingan.domain.exception.ValidationException;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IRevisionTaskRepository;
import org.delcom.ifs25046springbootbimbingan.usecase.BimbinganUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.RevisionTaskUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisAiUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RevisionTaskAndAiTests {
    private IRevisionTaskRepository repo;
    private ThesisUseCase thesisUseCase;
    private RevisionTaskUseCase taskUseCase;
    private User student;
    private User other;
    private int thesisId;

    @BeforeEach
    void setUp() {
        repo = new InMemoryRevisionTaskRepository();
        thesisUseCase = new ThesisUseCase(new InMemoryThesisRepository(), new InMemoryBimbinganRepository());
        taskUseCase = new RevisionTaskUseCase(repo, thesisUseCase);
        student = TestFixtures.user(1, Role.USER);
        other = TestFixtures.user(2, Role.USER);
        thesisId = thesisUseCase.create(student, "Judul", "Bidang", "Dosen", 0, 0, null, null).id();
    }

    @Test
    void addAndToggleTask() {
        RevisionTask task = taskUseCase.add(student, thesisId, "  Perbaiki bab 1 ", TaskSource.MANUAL);
        assertEquals("Perbaiki bab 1", task.title());
        assertFalse(task.done());
        taskUseCase.toggle(student, task.id(), true);
        assertTrue(repo.findById(task.id()).orElseThrow().done());
        assertEquals(1, taskUseCase.listForThesis(student, thesisId).size());
        assertEquals(1, taskUseCase.listForThesis(TestFixtures.user(9, Role.ADMIN), thesisId).size());
    }

    @Test
    void taskValidationAndOwnership() {
        assertThrows(ValidationException.class, () -> taskUseCase.add(student, thesisId, " ", TaskSource.MANUAL));
        assertThrows(ValidationException.class, () -> taskUseCase.add(other, thesisId, "x", TaskSource.MANUAL));
        assertThrows(ValidationException.class, () -> taskUseCase.listForThesis(other, thesisId));
        RevisionTask task = taskUseCase.add(student, thesisId, "x", TaskSource.MANUAL);
        assertThrows(ValidationException.class, () -> taskUseCase.toggle(other, task.id(), true));
        assertThrows(EntityNotFoundException.class, () -> taskUseCase.toggle(student, 77, true));
    }

    @Test
    void aiPreviewFiltersInvalidItemsThenApplySavesAsAiTasks() {
        var suggestions = List.of(
                new AiSuggestion("Tambah referensi jurnal", "Bab 2", 7, "Referensi kurang"),
                new AiSuggestion(" ", "Bab 3", 3, "judul kosong dibuang"),
                new AiSuggestion("Tambah data", "Bab 4", 0, "hari nol dibuang"));
        var ai = new ThesisAiUseCase(new InMemoryThesisAiService(suggestions), repo, new InMemoryBimbinganRepository(), thesisUseCase);

        List<AiSuggestion> preview = ai.generateSuggestions(student, thesisId, "  rekomendasi revisi  ");
        assertEquals(1, preview.size());

        List<RevisionTask> saved = ai.apply(student, thesisId, preview);
        assertEquals(TaskSource.AI, saved.get(0).source());
        assertEquals("Bab 2: Tambah referensi jurnal", saved.get(0).title());
    }

    @Test
    void aiRejectsEmptyPromptResultAndSelection() {
        var empty = new ThesisAiUseCase(new InMemoryThesisAiService(List.of()), repo, new InMemoryBimbinganRepository(), thesisUseCase);
        assertThrows(ValidationException.class, () -> empty.generateSuggestions(student, thesisId, " "));
        assertThrows(ValidationException.class, () -> empty.generateSuggestions(student, thesisId, "ada prompt"));
        assertThrows(ValidationException.class, () -> empty.apply(student, thesisId, List.of()));
        assertThrows(ValidationException.class, () -> empty.apply(student, thesisId, null));
        assertThrows(ValidationException.class, () -> empty.apply(other, thesisId,
                List.of(new AiSuggestion("x", "y", 1, "z"))));
    }

    @Test
    void bimbinganUseCaseIsWiredWithThesisRules() {
        assertNotNull(new BimbinganUseCase(new InMemoryBimbinganRepository(), thesisUseCase));
    }
}
