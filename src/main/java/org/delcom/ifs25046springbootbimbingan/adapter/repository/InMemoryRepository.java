package org.delcom.ifs25046springbootbimbingan.adapter.repository;

import org.delcom.ifs25046springbootbimbingan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IRepository;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/** Repository generik di memori untuk unit test (tanpa database). */
public class InMemoryRepository<T> implements IRepository<T, Integer> {
    private final Map<Integer, T> store = new LinkedHashMap<>();
    private final AtomicInteger sequence = new AtomicInteger();
    private final ToIntFunction<T> idOf;
    private final BiFunction<T, Integer, T> withId;

    public InMemoryRepository(ToIntFunction<T> idOf, BiFunction<T, Integer, T> withId) {
        this.idOf = idOf;
        this.withId = withId;
    }

    @Override
    public List<T> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public Optional<T> findById(Integer id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public T save(T entity) {
        int id = sequence.incrementAndGet();
        T saved = withId.apply(entity, id);
        store.put(id, saved);
        return saved;
    }

    @Override
    public void update(T entity) {
        int id = idOf.applyAsInt(entity);
        if (!store.containsKey(id)) {
            throw new EntityNotFoundException(id);
        }
        store.put(id, entity);
    }

    @Override
    public boolean deleteById(Integer id) {
        return store.remove(id) != null;
    }

    @Override
    public List<T> findBy(Predicate<T> predicate) {
        return store.values().stream().filter(predicate).toList();
    }
}
