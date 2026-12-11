package org.delcom.ifs25046springbootbimbingan.framework.auth;

import org.delcom.ifs25046springbootbimbingan.domain.repository.IPasswordHasher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** BCrypt: lambat dan ber-salt, sesuai §2.1 dokumen (jangan SHA-256). */
public class BcryptPasswordHasher implements IPasswordHasher {
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        return encoder.matches(rawPassword, passwordHash);
    }
}
