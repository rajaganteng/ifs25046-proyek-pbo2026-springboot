package org.delcom.ifs25046springbootbimbingan.usecase;

import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25046springbootbimbingan.domain.exception.ValidationException;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IPasswordHasher;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IUserRepository;

import java.util.List;

public class UserUseCase {
    private final IUserRepository userRepository;
    private final IPasswordHasher passwordHasher;

    public UserUseCase(IUserRepository userRepository, IPasswordHasher passwordHasher) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
    }

    /** Daftar seluruh user, hanya untuk ADMIN (read-only). */
    public List<User> listUsers(User requester) {
        requireAdmin(requester);
        return userRepository.findAll();
    }

    public void updateProfile(int userId, String fullName, String newPassword) {
        User user = find(userId);
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Nama lengkap tidak boleh kosong");
        }
        user.changeFullName(fullName.trim());
        if (newPassword != null && !newPassword.isEmpty()) {
            user.changePasswordHash(passwordHasher.hash(newPassword));
        }
        userRepository.update(user);
    }

    public void updatePhoto(int userId, String photoPath) {
        User user = find(userId);
        user.changePhotoPath(photoPath);
        userRepository.update(user);
    }

    private User find(int userId) {
        return userRepository.findById(userId).orElseThrow(() -> new EntityNotFoundException(userId));
    }

    private static void requireAdmin(User requester) {
        if (requester == null || !requester.isAdmin()) {
            throw new ValidationException("Hanya administrator yang dapat melihat daftar pengguna");
        }
    }
}
