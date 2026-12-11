package org.delcom.ifs25046springbootbimbingan.adapter.repository;

import org.delcom.ifs25046springbootbimbingan.domain.entity.Role;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IUserRepository;

import javax.sql.DataSource;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public class JdbcUserRepository implements IUserRepository {
    private static final String SELECT =
            "SELECT id, username, password_hash, full_name, role, photo_path FROM users";
    private final DataSource dataSource;

    public JdbcUserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<User> findAll() {
        return JdbcSupport.query(dataSource, SELECT + " ORDER BY full_name, id", JdbcUserRepository::map);
    }

    @Override
    public Optional<User> findById(Integer id) {
        return JdbcSupport.query(dataSource, SELECT + " WHERE id = ?", JdbcUserRepository::map, id)
                .stream().findFirst();
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return JdbcSupport.query(dataSource, SELECT + " WHERE username = ?", JdbcUserRepository::map, username)
                .stream().findFirst();
    }

    @Override
    public User saveNew(String username, String passwordHash, String fullName, Role role) {
        int id = JdbcSupport.insert(dataSource,
                "INSERT INTO users (username, password_hash, full_name, role) VALUES (?, ?, ?, ?)",
                username, passwordHash, fullName, role);
        return new User(id, username, passwordHash, fullName, role, null);
    }

    @Override
    public User save(User entity) {
        return saveNew(entity.getUsername(), entity.getPasswordHash(), entity.getFullName(), entity.getRole());
    }

    @Override
    public void update(User entity) {
        JdbcSupport.update(dataSource,
                "UPDATE users SET password_hash = ?, full_name = ?, photo_path = ? WHERE id = ?",
                entity.getPasswordHash(), entity.getFullName(), entity.getPhotoPath(), entity.getId());
    }

    @Override
    public boolean deleteById(Integer id) {
        return JdbcSupport.update(dataSource, "DELETE FROM users WHERE id = ?", id) > 0;
    }

    @Override
    public List<User> findBy(Predicate<User> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    private static User map(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new User(rs.getInt("id"), rs.getString("username"), rs.getString("password_hash"),
                rs.getString("full_name"), Role.valueOf(rs.getString("role")), rs.getString("photo_path"));
    }
}
