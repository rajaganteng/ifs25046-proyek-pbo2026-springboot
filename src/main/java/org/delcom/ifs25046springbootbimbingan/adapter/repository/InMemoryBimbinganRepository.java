package org.delcom.ifs25046springbootbimbingan.adapter.repository;

import org.delcom.ifs25046springbootbimbingan.domain.entity.Bimbingan;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IBimbinganRepository;

public class InMemoryBimbinganRepository extends InMemoryRepository<Bimbingan> implements IBimbinganRepository {
    public InMemoryBimbinganRepository() {
        super(Bimbingan::id, (b, id) -> new Bimbingan(id, b.thesisId(), b.userId(), b.type(),
                b.durationMinutes(), b.note(), b.proofPath(), b.createdAt()));
    }
}
