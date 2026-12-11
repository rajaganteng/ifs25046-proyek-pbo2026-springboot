package org.delcom.ifs25046springbootbimbingan.adapter.repository;

import org.delcom.ifs25046springbootbimbingan.domain.entity.Role;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IUserRepository;

import java.util.Optional;

public class InMemoryUserRepository extends InMemoryRepository<User> implements IUserRepository {

    public InMemoryUserRepository() {
        super(User::getId, (user, id) -> new User(id, user.getUsername(), user.getPasswordHash(),
                user.getFullName(), user.getRole(), user.getPhotoPath()));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return findBy(user -> user.getUsername().equals(username)).stream().findFirst();
    }

    @Override
    public User saveNew(String username, String passwordHash, String fullName, Role role) {
        return save(new User(0, username, passwordHash, fullName, role, null));
    }
}
