package org.delcom.ifs25046springbootbimbingan.domain.repository;

/** Port hashing password; implementasi BCrypt (salted) ada di framework/auth. */
public interface IPasswordHasher {
    String hash(String rawPassword);
    boolean matches(String rawPassword, String passwordHash);
}
