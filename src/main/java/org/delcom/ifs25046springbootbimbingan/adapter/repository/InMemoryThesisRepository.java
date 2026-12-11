package org.delcom.ifs25046springbootbimbingan.adapter.repository;

import org.delcom.ifs25046springbootbimbingan.domain.entity.Thesis;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IThesisRepository;

public class InMemoryThesisRepository extends InMemoryRepository<Thesis> implements IThesisRepository {
    public InMemoryThesisRepository() {
        super(Thesis::id, (t, id) -> new Thesis(id, t.userId(), t.title(), t.category(), t.supervisor(),
                t.progress(), t.minProgress(), t.status(), t.deadline(), t.coverPath(), t.updatedAt()));
    }
}
