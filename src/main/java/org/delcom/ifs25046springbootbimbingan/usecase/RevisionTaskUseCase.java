package org.delcom.ifs25046springbootbimbingan.usecase;

import org.delcom.ifs25046springbootbimbingan.domain.entity.RevisionTask;
import org.delcom.ifs25046springbootbimbingan.domain.entity.TaskSource;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25046springbootbimbingan.domain.exception.ValidationException;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IRevisionTaskRepository;

import java.time.LocalDateTime;
import java.util.List;

public class RevisionTaskUseCase {
    private final IRevisionTaskRepository taskRepository;
    private final ThesisUseCase thesisUseCase;

    public RevisionTaskUseCase(IRevisionTaskRepository taskRepository, ThesisUseCase thesisUseCase) {
        this.taskRepository = taskRepository;
        this.thesisUseCase = thesisUseCase;
    }

    public RevisionTask add(User user, int thesisId, String title, TaskSource source) {
        thesisUseCase.findOwned(user, thesisId);
        if (title == null || title.isBlank()) {
            throw new ValidationException("Judul tugas tidak boleh kosong");
        }
        return taskRepository.save(new RevisionTask(0, thesisId, title.trim(), source, false,
                LocalDateTime.now()));
    }

    public List<RevisionTask> listForThesis(User user, int thesisId) {
        if (!user.isAdmin()) {
            thesisUseCase.findOwned(user, thesisId);
        }
        return taskRepository.findBy(task -> task.thesisId() == thesisId);
    }

    public void toggle(User user, int taskId, boolean done) {
        RevisionTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException(taskId));
        thesisUseCase.findOwned(user, task.thesisId());
        taskRepository.update(new RevisionTask(task.id(), task.thesisId(), task.title(),
                task.source(), done, task.createdAt()));
    }
}
