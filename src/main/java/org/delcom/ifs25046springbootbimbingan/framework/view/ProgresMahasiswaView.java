package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25046springbootbimbingan.adapter.presenter.ThesisPresenter;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Bimbingan;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Thesis;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IUserRepository;
import org.delcom.ifs25046springbootbimbingan.framework.auth.AuthSession;
import org.delcom.ifs25046springbootbimbingan.usecase.BimbinganUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.UserUseCase;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Halaman "/progres-mahasiswa" khusus ADMIN: progres semua TA dan riwayat bimbingan (read-only). */
@Route(value = "progres-mahasiswa", layout = MainLayout.class)
@PageTitle("Progres Mahasiswa | Bimbinganta")
public class ProgresMahasiswaView extends VerticalLayout implements BeforeEnterObserver {
    private final IUserRepository users;
    private final UserUseCase userUseCase;
    private final ThesisUseCase thesisUseCase;
    private final BimbinganUseCase bimbinganUseCase;
    private final ThesisPresenter presenter;

    public ProgresMahasiswaView(IUserRepository users, UserUseCase userUseCase, ThesisUseCase thesisUseCase,
                                BimbinganUseCase bimbinganUseCase, ThesisPresenter presenter) {
        this.users = users;
        this.userUseCase = userUseCase;
        this.thesisUseCase = thesisUseCase;
        this.bimbinganUseCase = bimbinganUseCase;
        this.presenter = presenter;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> admin = AuthSession.currentUser(users).filter(User::isAdmin);
        if (admin.isEmpty()) {
            event.forwardTo(ThesisView.class);
            return;
        }
        render(admin.get());
    }

    private void render(User admin) {
        removeAll();
        Map<Integer, String> names = userUseCase.listUsers(admin).stream()
                .collect(Collectors.toMap(User::getId, User::getFullName));

        Grid<Thesis> progress = new Grid<>(Thesis.class, false);
        progress.addColumn(thesis -> names.getOrDefault(thesis.userId(), "-")).setHeader("Mahasiswa").setAutoWidth(true);
        progress.addColumn(Thesis::title).setHeader("Judul");
        progress.addComponentColumn(thesis -> UiKit.progress(thesis.progress())).setHeader("Progres");
        progress.addComponentColumn(thesis -> UiKit.badge(presenter.statusLabel(thesis.status()),
                UiKit.statusVariant(thesis.status()))).setHeader("Status");
        progress.addColumn(thesis -> presenter.deadlineLabel(thesis.deadline())).setHeader("Tenggat");
        progress.setItems(thesisUseCase.listFor(admin, LocalDate.now()));
        progress.setHeight("320px");

        Grid<Bimbingan> log = new Grid<>(Bimbingan.class, false);
        log.addColumn(item -> presenter.dateTimeLabel(item.createdAt())).setHeader("Waktu").setAutoWidth(true);
        log.addColumn(item -> presenter.bimbinganLabel(item)).setHeader("Sesi").setAutoWidth(true);
        log.addColumn(Bimbingan::note).setHeader("Catatan");
        log.addColumn(item -> names.getOrDefault(item.userId(), "-")).setHeader("Pelaku").setAutoWidth(true);
        log.setItems(List.<Bimbingan>of());
        log.setAllRowsVisible(true);

        progress.asSingleSelect().addValueChangeListener(event -> {
            Thesis picked = event.getValue();
            log.setItems(picked == null
                    ? List.<Bimbingan>of()
                    : bimbinganUseCase.listForThesis(admin, picked.id()));
        });

        add(UiKit.pageTitle("Progres Mahasiswa"),
                UiKit.card(new Span("Pilih baris untuk melihat riwayat bimbingan."), progress),
                UiKit.card(new H3("Riwayat Bimbingan"), log));
    }
}
