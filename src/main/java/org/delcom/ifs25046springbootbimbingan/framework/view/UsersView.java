package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Role;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IUserRepository;
import org.delcom.ifs25046springbootbimbingan.framework.auth.AuthSession;
import org.delcom.ifs25046springbootbimbingan.usecase.UserUseCase;

import java.util.Optional;

/** Halaman "/users" khusus ADMIN (read-only). */
@Route(value = "users", layout = MainLayout.class)
@PageTitle("Users | Bimbinganta")
public class UsersView extends VerticalLayout implements BeforeEnterObserver {
    private final IUserRepository users;
    private final UserUseCase userUseCase;

    public UsersView(IUserRepository users, UserUseCase userUseCase) {
        this.users = users;
        this.userUseCase = userUseCase;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> admin = AuthSession.currentUser(users).filter(User::isAdmin);
        if (admin.isEmpty()) {
            event.forwardTo(ThesisView.class);
            return;
        }
        removeAll();
        Grid<User> grid = new Grid<>(User.class, false);
        grid.addColumn(User::getUsername).setHeader("Username");
        grid.addColumn(User::getFullName).setHeader("Nama");
        grid.addComponentColumn(item -> UiKit.badge(item.getRole().name(),
                item.getRole() == Role.ADMIN ? "purple" : "blue")).setHeader("Role");
        grid.setItems(userUseCase.listUsers(admin.get()));
        grid.setAllRowsVisible(true);
        add(UiKit.pageTitle("Users"), UiKit.card(grid));
    }
}
