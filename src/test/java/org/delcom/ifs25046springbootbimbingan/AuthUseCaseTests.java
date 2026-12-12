package org.delcom.ifs25046springbootbimbingan;

import org.delcom.ifs25046springbootbimbingan.adapter.repository.InMemoryUserRepository;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Role;
import org.delcom.ifs25046springbootbimbingan.domain.exception.ValidationException;
import org.delcom.ifs25046springbootbimbingan.usecase.AuthUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthUseCaseTests {
    private AuthUseCase auth;

    @BeforeEach
    void setUp() {
        auth = new AuthUseCase(new InMemoryUserRepository(), TestFixtures.FAKE_HASHER);
    }

    @Test
    void registerCreatesUserRoleAndTrimsValues() {
        var user = auth.register("  budi  ", "password123", "  Budi Santoso ");
        assertEquals("budi", user.getUsername());
        assertEquals("Budi Santoso", user.getFullName());
        assertEquals(Role.USER, user.getRole());
    }

    @Test
    void registerRejectsInvalidInput() {
        assertThrows(ValidationException.class, () -> auth.register(" ", "password123", "x"));
        assertThrows(ValidationException.class, () -> auth.register("a", "", "x"));
        assertThrows(ValidationException.class, () -> auth.register("a", null, "x"));
        assertThrows(ValidationException.class, () -> auth.register("a", "password123", " "));
    }

    @Test
    void registerAcceptsAnyPasswordLength() {
        assertEquals("a", auth.register("a", "1", "Satu").getUsername());
        assertEquals("b", auth.register("b", "x", "Dua").getUsername());
    }

    @Test
    void registerRejectsDuplicateUsername() {
        auth.register("budi", "password123", "Budi");
        assertThrows(ValidationException.class, () -> auth.register("budi", "password123", "Lain"));
    }

    @Test
    void loginSucceedsAndFailsWithSameMessage() {
        auth.register("budi", "password123", "Budi");
        assertEquals("budi", auth.login("budi", "password123").getUsername());
        ValidationException wrongPassword = assertThrows(ValidationException.class,
                () -> auth.login("budi", "salah-banget"));
        ValidationException unknownUser = assertThrows(ValidationException.class,
                () -> auth.login("tidak-ada", "password123"));
        assertEquals(wrongPassword.getMessage(), unknownUser.getMessage());
    }

    @Test
    void loginRequiresCredentials() {
        assertThrows(ValidationException.class, () -> auth.login(null, "x"));
        assertThrows(ValidationException.class, () -> auth.login(" ", "x"));
        assertThrows(ValidationException.class, () -> auth.login("a", ""));
    }

    @Test
    void nullFieldsAreRejectedWithoutNullPointer() {
        assertThrows(ValidationException.class, () -> auth.register(null, "password123", "Budi"));
        assertThrows(ValidationException.class, () -> auth.register("budi", "password123", null));
        assertThrows(ValidationException.class, () -> auth.login("budi", null));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin(null, "admin12345"));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin("admin", null));
    }

    @Test
    void ensureRootAdminCreatesOnceAndValidatesConfig() {
        var first = auth.ensureRootAdmin("admin", "admin12345");
        var second = auth.ensureRootAdmin("admin", "admin12345");
        assertEquals(Role.ADMIN, first.getRole());
        assertEquals(first.getId(), second.getId());
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin(" ", "x"));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin("admin", " "));
    }
}
