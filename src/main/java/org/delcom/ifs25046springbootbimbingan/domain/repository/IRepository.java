package org.delcom.ifs25046springbootbimbingan.domain.repository;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Port generik yang dipakai ulang oleh semua repository. */
public interface IRepository<T, I> {
    List<T> findAll();
    Optional<T> findById(I id);
    /** Menyimpan entitas baru dan mengembalikannya dengan ID yang dibuat. */
    T save(T entity);
    void update(T entity);
    boolean deleteById(I id);
    List<T> findBy(Predicate<T> predicate);
}
