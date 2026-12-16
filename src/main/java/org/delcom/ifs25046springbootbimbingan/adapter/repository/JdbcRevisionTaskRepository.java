package org.delcom.ifs25046springbootbimbingan.adapter.repository;

import org.delcom.ifs25046springbootbimbingan.domain.entity.RevisionTask;
import org.delcom.ifs25046springbootbimbingan.domain.entity.TaskSource;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IRevisionTaskRepository;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public class JdbcRevisionTaskRepository implements IRevisionTaskRepository {
    private static final String SELECT_ALL = """
            SELECT id, thesis_id, title, source, done, created_at FROM revision_tasks ORDER BY done, id""";
    private static final String SELECT_BY_ID = """
            SELECT id, thesis_id, title, source, done, created_at FROM revision_tasks WHERE id = ?""";
    private final DataSource dataSource;

    public JdbcRevisionTaskRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<RevisionTask> findAll() {
        return JdbcSupport.query(dataSource, SELECT_ALL, JdbcRevisionTaskRepository::map);
    }

    @Override
    public Optional<RevisionTask> findById(Integer id) {
        return JdbcSupport.query(dataSource, SELECT_BY_ID, JdbcRevisionTaskRepository::map, id)
                .stream().findFirst();
    }

    @Override
    public RevisionTask save(RevisionTask t) {
        int id = JdbcSupport.insert(dataSource,
                "INSERT INTO revision_tasks (thesis_id, title, source, done, created_at) VALUES (?, ?, ?, ?, ?)",
                t.thesisId(), t.title(), t.source(), t.done(), t.createdAt());
        return findById(id).orElseThrow();
    }

    @Override
    public void update(RevisionTask t) {
        JdbcSupport.update(dataSource, "UPDATE revision_tasks SET done = ? WHERE id = ?", t.done(), t.id());
    }

    @Override
    public boolean deleteById(Integer id) {
        return JdbcSupport.update(dataSource, "DELETE FROM revision_tasks WHERE id = ?", id) > 0;
    }

    @Override
    public List<RevisionTask> findBy(Predicate<RevisionTask> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    private static RevisionTask map(ResultSet rs) throws SQLException {
        return new RevisionTask(rs.getInt("id"), rs.getInt("thesis_id"), rs.getString("title"),
                TaskSource.valueOf(rs.getString("source")), rs.getBoolean("done"),
                rs.getTimestamp("created_at").toLocalDateTime());
    }
}
