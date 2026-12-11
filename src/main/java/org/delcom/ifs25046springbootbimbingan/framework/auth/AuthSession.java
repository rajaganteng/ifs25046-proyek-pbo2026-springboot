package org.delcom.ifs25046springbootbimbingan.framework.auth;

import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IUserRepository;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.WrappedSession;

import java.util.Optional;

/**
 * Menyimpan ID pengguna yang login di HttpSession. Login lewat form HTML (LoginController)
 * dan login lewat Vaadin memakai penyimpanan yang sama, sehingga keduanya saling terbaca.
 */
public final class AuthSession {
    public static final String USER_ID_KEY = "bimbingan.currentUserId";

    private AuthSession() {
    }

    public static void login(User user) {
        WrappedSession session = httpSession();
        if (session != null) {
            session.setAttribute(USER_ID_KEY, user.getId());
        }
    }

    public static void logout() {
        WrappedSession session = httpSession();
        if (session != null) {
            session.removeAttribute(USER_ID_KEY);
        }
    }

    public static Optional<User> currentUser(IUserRepository userRepository) {
        WrappedSession session = httpSession();
        if (session == null || !(session.getAttribute(USER_ID_KEY) instanceof Integer userId)) {
            return Optional.empty();
        }
        return userRepository.findById(userId);
    }

    private static WrappedSession httpSession() {
        VaadinRequest request = VaadinService.getCurrentRequest();
        return request == null ? null : request.getWrappedSession();
    }
}
