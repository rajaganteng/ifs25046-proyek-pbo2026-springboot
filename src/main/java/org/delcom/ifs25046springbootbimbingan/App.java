package org.delcom.ifs25046springbootbimbingan;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.theme.lumo.Lumo;
import com.vaadin.flow.component.dependency.StyleSheet;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;

/** Titik masuk aplikasi: memuat .env lalu menjalankan Spring Boot + Vaadin. */
@SpringBootApplication
@StyleSheet(Lumo.STYLESHEET)
public class App implements AppShellConfigurator {

    public static void main(String[] args) throws IOException {
        DotEnv.load();
        SpringApplication.run(App.class, args);
    }

    @Override
    public void configurePage(AppShellSettings settings) {
        settings.addMetaTag("description", "Bimbinganta: kelola bimbingan, revisi, dan tugas akhir.");
        settings.addLink("stylesheet", "/styles.css");
    }
}
