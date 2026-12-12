package org.delcom.ifs25046springbootbimbingan;

import org.delcom.ifs25046springbootbimbingan.adapter.repository.InMemoryUserRepository;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Role;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25046springbootbimbingan.domain.exception.ValidationException;
import org.delcom.ifs25046springbootbimbingan.usecase.AuthUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.UserUseCase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserUseCaseTests {

    @Test
    void onlyAdminCanListUsers() {
        var repo = new InMemoryUserRepository();
        var auth = new AuthUseCase(repo, TestFixtures.FAKE_HASHER);
        var users = new UserUseCase(repo, TestFixtures.FAKE_HASHER);
        User admin = auth.ensureRootAdmin("admin", "admin12345");
        User student = auth.register("budi", "password123", "Budi");
        assertEquals(2, users.listUsers(admin).size());
        assertThrows(ValidationException.class, () -> users.listUsers(student));
        assertThrows(ValidationException.class, () -> users.listUsers(null));
    }

    @Test
    void updateProfileChangesNameAndOptionalPassword() {
        var repo = new InMemoryUserRepository();
        var auth = new AuthUseCase(repo, TestFixtures.FAKE_HASHER);
        var users = new UserUseCase(repo, TestFixtures.FAKE_HASHER);
        User student = auth.register("budi", "password123", "Budi");

        users.updateProfile(student.getId(), "Budi Baru", null);
        assertEquals("Budi Baru", repo.findById(student.getId()).orElseThrow().getFullName());
        assertEquals("hash:password123", repo.findById(student.getId()).orElseThrow().getPasswordHash());

        users.updateProfile(student.getId(), "Budi Baru", "password456");
        assertEquals("hash:password456", repo.findById(student.getId()).orElseThrow().getPasswordHash());
    }

    @Test
    void updateProfileValidatesInput() {
        var repo = new InMemoryUserRepository();
        var users = new UserUseCase(repo, TestFixtures.FAKE_HASHER);
        User student = repo.saveNew("budi", "h", "Budi", Role.USER);
        assertThrows(ValidationException.class, () -> users.updateProfile(student.getId(), " ", null));
        assertThrows(ValidationException.class, () -> users.updateProfile(student.getId(), null, null));
        users.updateProfile(student.getId(), "Budi", "");
        assertEquals("h", repo.findById(student.getId()).orElseThrow().getPasswordHash());
        assertThrows(EntityNotFoundException.class, () -> users.updateProfile(99, "X", null));
    }

    @Test
    void updatePhotoStoresPath() {
        var repo = new InMemoryUserRepository();
        var users = new UserUseCase(repo, TestFixtures.FAKE_HASHER);
        User student = repo.saveNew("budi", "h", "Budi", Role.USER);
        users.updatePhoto(student.getId(), "foto.png");
        assertEquals("foto.png", repo.findById(student.getId()).orElseThrow().getPhotoPath());
        assertThrows(EntityNotFoundException.class, () -> users.updatePhoto(99, "x.png"));
    }
}
