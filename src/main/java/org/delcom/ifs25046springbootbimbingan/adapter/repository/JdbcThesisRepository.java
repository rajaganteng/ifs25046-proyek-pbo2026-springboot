package org.delcom.ifs25046springbootbimbingan.adapter.repository;

import org.delcom.ifs25046springbootbimbingan.domain.entity.Thesis;
import org.delcom.ifs25046springbootbimbingan.domain.entity.ThesisStatus;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IThesisRepository;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public class JdbcThesisRepository implements IThesisRepository {
    private static final String SELECT_ALL = """
            SELECT id, user_id, title, category, supervisor, progress, min_progress, status, deadline, cover_path, updated_at
            FROM theses ORDER BY updated_at DESC, id DESC""";
    private static final String SELECT_BY_ID = """
            SELECT id, user_id, title, category, supervisor, progress, min_progress, status, deadline, cover_path, updated_at
            FROM theses WHERE id = ?""";
    private final DataSource dataSource;

    public JdbcThesisRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Thesis> findAll() {
        return JdbcSupport.query(dataSource, SELECT_ALL, JdbcThesisRepository::map);
    }

    @Override
    public Optional<Thesis> findById(Integer id) {
        return JdbcSupport.query(dataSource, SELECT_BY_ID, JdbcThesisRepository::map, id)
                .stream().findFirst();
    }

    @Override
    public Thesis save(Thesis t) {
        int id = JdbcSupport.insert(dataSource, """
                        INSERT INTO theses (user_id, title, category, supervisor, progress, min_progress,
                                            status, deadline, cover_path, updated_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                t.userId(), t.title(), t.category(), t.supervisor(), t.progress(), t.minProgress(),
                t.status(), t.deadline(), t.coverPath(), t.updatedAt());
        return findById(id).orElseThrow();
    }

    @Override
    public void update(Thesis t) {
        JdbcSupport.update(dataSource, """
                        UPDATE theses SET title = ?, category = ?, supervisor = ?, progress = ?, min_progress = ?,
                                          status = ?, deadline = ?, cover_path = ?, updated_at = ?
                        WHERE id = ?
                        """,
                t.title(), t.category(), t.supervisor(), t.progress(), t.minProgress(),
                t.status(), t.deadline(), t.coverPath(), t.updatedAt(), t.id());
    }

    @Override
    public boolean deleteById(Integer id) {
        return JdbcSupport.update(dataSource, "DELETE FROM theses WHERE id = ?", id) > 0;
    }

    @Override
    public List<Thesis> findBy(Predicate<Thesis> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    private static Thesis map(ResultSet rs) throws SQLException {
        java.sql.Date deadline = rs.getDate("deadline");
        return new Thesis(rs.getInt("id"), rs.getInt("user_id"), rs.getString("title"),
                rs.getString("category"), rs.getString("supervisor"), rs.getInt("progress"),
                rs.getInt("min_progress"), ThesisStatus.valueOf(rs.getString("status")),
                deadline == null ? null : deadline.toLocalDate(), rs.getString("cover_path"),
                rs.getTimestamp("updated_at").toLocalDateTime());
    }
}
