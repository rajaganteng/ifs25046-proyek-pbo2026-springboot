package org.delcom.ifs25046springbootbimbingan;

import org.delcom.ifs25046springbootbimbingan.domain.entity.Role;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IPasswordHasher;

/** Hasher palsu untuk unit test domain/usecase (tanpa BCrypt). */
final class TestFixtures {
    static final IPasswordHasher FAKE_HASHER = new IPasswordHasher() {
        @Override
        public String hash(String rawPassword) {
            return "hash:" + rawPassword;
        }

        @Override
        public boolean matches(String rawPassword, String passwordHash) {
            return ("hash:" + rawPassword).equals(passwordHash);
        }
    };

    private TestFixtures() {
    }

    static User user(int id, Role role) {
        return new User(id, "user" + id, "hash:password123", "User " + id, role, null);
    }
}
