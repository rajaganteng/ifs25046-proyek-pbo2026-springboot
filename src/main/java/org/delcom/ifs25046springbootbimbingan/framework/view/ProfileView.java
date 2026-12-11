package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25046springbootbimbingan.adapter.storage.FileStorage;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IUserRepository;
import org.delcom.ifs25046springbootbimbingan.framework.auth.AuthSession;
import org.delcom.ifs25046springbootbimbingan.usecase.UserUseCase;

import java.util.Optional;

/** Halaman "/profile" (USER & ADMIN): nama, password baru opsional, dan foto profil. */
@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil | Bimbinganta")
public class ProfileView extends VerticalLayout implements BeforeEnterObserver {
    private final IUserRepository users;
    private final UserUseCase userUseCase;
    private final FileStorage storage;

    public ProfileView(IUserRepository users, UserUseCase userUseCase, FileStorage storage) {
        this.users = users;
        this.userUseCase = userUseCase;
        this.storage = storage;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> current = AuthSession.currentUser(users);
        if (current.isEmpty()) {
            event.forwardTo(LoginRedirectView.class);
            return;
        }
        render(current.get());
    }

    private void render(User user) {
        removeAll();
        Span photoSpan = new Span();
        VerticalLayout photoBox = new VerticalLayout();
        if (user.getPhotoPath() != null) {
            com.vaadin.flow.component.html.Image photo =
                    new com.vaadin.flow.component.html.Image("/uploads/" + user.getPhotoPath(), "Foto profil");
            photo.addClassName("thumb-large");
            photoBox.add(photo);
        } else {
            photoBox.add(photoSpan);
            photoSpan.setText("Belum ada foto profil");
            photoSpan.addClassName("muted");
        }

        TextField name = new TextField("Nama lengkap");
        name.setValue(user.getFullName());
        name.setWidthFull();
        PasswordField password = new PasswordField("Password baru (kosongkan jika tidak diubah)");
        password.setWidthFull();
        ImageUpload photoUpload = new ImageUpload("Ganti foto profil");

        Button save = new Button("Simpan", event -> ViewSupport.attempt(() -> {
            userUseCase.updateProfile(user.getId(), name.getValue(), password.getValue());
            if (photoUpload.hasFile()) {
                userUseCase.updatePhoto(user.getId(), photoUpload.save(storage));
            }
            Notification.show("Profil diperbarui");
            render(users.findById(user.getId()).orElse(user));
        }));
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClassName("btn-gradient");

        VerticalLayout form = new VerticalLayout(name, password, photoUpload, save);
        form.setPadding(false);
        form.setMaxWidth("420px");
        add(UiKit.pageTitle("Profil"), UiKit.card(photoBox, form));
    }
}
