package org.delcom.ifs25046springbootbimbingan.adapter.repository;

import org.delcom.ifs25046springbootbimbingan.domain.entity.RevisionTask;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IRevisionTaskRepository;

public class InMemoryRevisionTaskRepository extends InMemoryRepository<RevisionTask>
        implements IRevisionTaskRepository {
    public InMemoryRevisionTaskRepository() {
        super(RevisionTask::id, (t, id) -> new RevisionTask(id, t.thesisId(), t.title(), t.source(),
                t.done(), t.createdAt()));
    }
}
