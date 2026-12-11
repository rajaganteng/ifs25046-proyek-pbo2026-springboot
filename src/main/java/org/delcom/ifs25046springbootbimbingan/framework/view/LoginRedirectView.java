package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.framework.auth.AuthSession;
import org.delcom.ifs25046springbootbimbingan.usecase.AuthUseCase;

@Route("login")
@PageTitle("Masuk | Bimbinganta")
public class LoginRedirectView extends VerticalLayout {

    public LoginRedirectView(AuthUseCase authUseCase) {
        setSizeFull();
        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        addClassName("auth-page");

        TextField username = new TextField("Username");
        username.setWidthFull();
        PasswordField password = new PasswordField("Password");
        password.setWidthFull();
        Runnable submit = () -> ViewSupport.attempt(() -> {
            User user = authUseCase.login(username.getValue(), password.getValue());
            AuthSession.login(user);
            UI.getCurrent().navigate("");
        });
        password.addKeyPressListener(Key.ENTER, event -> submit.run());

        // Id ditaruh pada <input> native di dalam field (bukan pada pembungkus vaadin-text-field),
        // sehingga selector #login-username dan #login-password bisa mengisi nilainya secara langsung.
        username.getElement().executeJs("this.querySelector('input').id = 'login-username'");
        password.getElement().executeJs("this.querySelector('input').id = 'login-password'");

        Button masuk = new Button("Masuk", event -> submit.run());
        masuk.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        masuk.addClassName("btn-gradient");
        masuk.setId("login-submit");
        masuk.setWidthFull();
        Button daftar = new Button("Daftar", event -> UI.getCurrent().navigate("register"));
        daftar.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        daftar.addClassName("btn-ghost");

        add(UiKit.authCard("Selamat datang kembali",
                "Kelola progres bimbingan, revisi, dan tugas akhir dalam satu tempat.",
                new H2("Masuk ke akun"),
                new Span("Gunakan akun mahasiswa atau dosen pembimbing"),
                username, password, masuk, daftar));
    }
}
