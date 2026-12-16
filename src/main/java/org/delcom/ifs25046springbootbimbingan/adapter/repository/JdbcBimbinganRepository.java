package org.delcom.ifs25046springbootbimbingan.adapter.repository;

import org.delcom.ifs25046springbootbimbingan.domain.entity.Bimbingan;
import org.delcom.ifs25046springbootbimbingan.domain.entity.BimbinganType;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IBimbinganRepository;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public class JdbcBimbinganRepository implements IBimbinganRepository {
    private static final String SELECT_ALL = """
            SELECT id, thesis_id, user_id, type, duration_minutes, note, proof_path, created_at
            FROM bimbingan ORDER BY created_at DESC, id DESC""";
    private static final String SELECT_BY_ID = """
            SELECT id, thesis_id, user_id, type, duration_minutes, note, proof_path, created_at
            FROM bimbingan WHERE id = ?""";
    private final DataSource dataSource;

    public JdbcBimbinganRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Bimbingan> findAll() {
        return JdbcSupport.query(dataSource, SELECT_ALL, JdbcBimbinganRepository::map);
    }

    @Override
    public Optional<Bimbingan> findById(Integer id) {
        return JdbcSupport.query(dataSource, SELECT_BY_ID, JdbcBimbinganRepository::map, id)
                .stream().findFirst();
    }

    @Override
    public Bimbingan save(Bimbingan b) {
        int id = JdbcSupport.insert(dataSource, """
                        INSERT INTO bimbingan (thesis_id, user_id, type, duration_minutes, note, proof_path, created_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """,
                b.thesisId(), b.userId(), b.type(), b.durationMinutes(), b.note(), b.proofPath(), b.createdAt());
        return findById(id).orElseThrow();
    }

    @Override
    public void update(Bimbingan b) {
        JdbcSupport.update(dataSource,
                "UPDATE bimbingan SET type = ?, duration_minutes = ?, note = ?, proof_path = ? WHERE id = ?",
                b.type(), b.durationMinutes(), b.note(), b.proofPath(), b.id());
    }

    @Override
    public boolean deleteById(Integer id) {
        return JdbcSupport.update(dataSource, "DELETE FROM bimbingan WHERE id = ?", id) > 0;
    }

    @Override
    public List<Bimbingan> findBy(Predicate<Bimbingan> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    private static Bimbingan map(ResultSet rs) throws SQLException {
        return new Bimbingan(rs.getInt("id"), rs.getInt("thesis_id"), rs.getInt("user_id"),
                BimbinganType.valueOf(rs.getString("type")), rs.getInt("duration_minutes"),
                rs.getString("note"), rs.getString("proof_path"), rs.getTimestamp("created_at").toLocalDateTime());
    }
}
