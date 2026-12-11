package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25046springbootbimbingan.usecase.AuthUseCase;

@Route("register")
@PageTitle("Daftar | Bimbinganta")
public class RegisterView extends VerticalLayout {

    public RegisterView(AuthUseCase authUseCase) {
        setSizeFull();
        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        addClassName("auth-page");

        TextField fullName = new TextField("Nama lengkap");
        fullName.setWidthFull();
        TextField username = new TextField("Username");
        username.setWidthFull();
        PasswordField password = new PasswordField("Password");
        password.setWidthFull();

        Button daftar = new Button("Daftar", event -> ViewSupport.attempt(() -> {
            authUseCase.register(username.getValue(), password.getValue(), fullName.getValue());
            Notification.show("Akun berhasil dibuat, silakan masuk.");
            UI.getCurrent().navigate("login");
        }));
        daftar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        daftar.addClassName("btn-gradient");
        daftar.setWidthFull();
        Button kembali = new Button("Sudah punya akun? Masuk", event -> UI.getCurrent().navigate("login"));
        kembali.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        kembali.addClassName("btn-ghost");

        add(UiKit.authCard("Bergabung sekarang",
                "Buat akun mahasiswa untuk mengajukan tugas akhir dan mencatat bimbingan.",
                new H2("Daftar akun"), fullName, username, password, daftar, kembali));
    }
}
