package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IUserRepository;
import org.delcom.ifs25046springbootbimbingan.framework.auth.AuthSession;

import java.util.Optional;

/** Layout utama: navbar Bimbinganta dengan menu sesuai peran dan tombol keluar. */
public class MainLayout extends AppLayout {

    public MainLayout(IUserRepository users) {
        Span brand = new Span("Bimbinganta");
        brand.addClassName("brand");

        HorizontalLayout links = new HorizontalLayout(
                link("Dashboard", ThesisView.class),
                link("Profil", ProfileView.class));
        links.setAlignItems(FlexComponent.Alignment.CENTER);
        Optional<User> current = AuthSession.currentUser(users);
        if (current.isPresent() && current.get().isAdmin()) {
            links.add(link("Users", UsersView.class), link("Progres Mahasiswa", ProgresMahasiswaView.class));
        }

        Button logout = new Button("Logout", event -> {
            AuthSession.logout();
            UI.getCurrent().getPage().setLocation("/login");
        });
        logout.addClassName("logout-btn");

        addToNavbar(brand, links, logout);
    }

    private static RouterLink link(String text, Class<? extends Component> target) {
        RouterLink link = new RouterLink(text, target);
        link.addClassName("nav-link");
        return link;
    }
}
