package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25046springbootbimbingan.adapter.presenter.ThesisPresenter;
import org.delcom.ifs25046springbootbimbingan.adapter.storage.FileStorage;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Bimbingan;
import org.delcom.ifs25046springbootbimbingan.domain.entity.RevisionTask;
import org.delcom.ifs25046springbootbimbingan.domain.entity.TaskSource;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Thesis;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IUserRepository;
import org.delcom.ifs25046springbootbimbingan.framework.auth.AuthSession;
import org.delcom.ifs25046springbootbimbingan.usecase.BimbinganUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.RevisionTaskUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisAiUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisUseCase;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Dashboard "/": statistik, filter & urutan, tabel tugas akhir, lalu detail bimbingan dan checklist. */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Dashboard | Bimbinganta")
public class ThesisView extends VerticalLayout implements BeforeEnterObserver {
    private static final String ALL_STATUS = "SEMUA";

    private final IUserRepository users;
    private final ThesisUseCase thesisUseCase;
    private final BimbinganUseCase bimbinganUseCase;
    private final RevisionTaskUseCase taskUseCase;
    private final ThesisAiUseCase thesisAiUseCase;
    private final FileStorage storage;
    private final ThesisPresenter presenter;

    private User user;
    private Thesis selected;
    private List<Thesis> all = List.of();
    private List<Thesis> visible = List.of();

    private final Div stats = new Div();
    private final TextField search = new TextField("Cari");
    private final Select<String> statusFilter = new Select<>();
    private final Select<String> sortOrder = new Select<>();
    private final Grid<Thesis> grid = new Grid<>(Thesis.class, false);
    private final VerticalLayout detail = new VerticalLayout();

    public ThesisView(IUserRepository users, ThesisUseCase thesisUseCase, BimbinganUseCase bimbinganUseCase,
                      RevisionTaskUseCase taskUseCase, ThesisAiUseCase thesisAiUseCase, FileStorage storage,
                      ThesisPresenter presenter) {
        this.users = users;
        this.thesisUseCase = thesisUseCase;
        this.bimbinganUseCase = bimbinganUseCase;
        this.taskUseCase = taskUseCase;
        this.thesisAiUseCase = thesisAiUseCase;
        this.storage = storage;
        this.presenter = presenter;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> current = AuthSession.currentUser(users);
        if (current.isEmpty()) {
            event.forwardTo(LoginRedirectView.class);
            return;
        }
        user = current.get();
        buildLayout();
        reload();
    }

    private void buildLayout() {
        removeAll();

        Button newThesis = new Button("+ Tambah Tugas Akhir",
                event -> new ThesisDialog(thesisUseCase, storage, user, null, this::reload).open());
        newThesis.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        newThesis.addClassName("btn-gradient");
        newThesis.setVisible(!user.isAdmin());

        search.setPlaceholder("Judul tugas akhir");
        search.setValueChangeMode(ValueChangeMode.EAGER);
        search.addValueChangeListener(event -> applyFilters());
        search.setWidth("280px");

        statusFilter.setLabel("Status");
        statusFilter.setItems(List.of(ALL_STATUS, "BIMBINGAN", "REVISI", "SIDANG", "SELESAI"));
        statusFilter.setValue(ALL_STATUS);
        statusFilter.addValueChangeListener(event -> applyFilters());
        statusFilter.setWidth("180px");

        sortOrder.setLabel("Urutkan");
        sortOrder.setItems(List.of("Terbaru", "Tenggat terdekat", "Progres terendah"));
        sortOrder.setValue("Terbaru");
        sortOrder.addValueChangeListener(event -> applyFilters());
        sortOrder.setWidth("200px");

        Div toolbar = new Div(search, statusFilter, sortOrder, newThesis);
        toolbar.addClassName("toolbar");

        grid.addColumn(thesis -> visible.indexOf(thesis) + 1).setHeader("No.").setFlexGrow(0);
        grid.addColumn(Thesis::title).setHeader("Judul");
        grid.addComponentColumn(thesis -> UiKit.badge(presenter.statusLabel(thesis.status()),
                UiKit.statusVariant(thesis.status()))).setHeader("Status");
        grid.addComponentColumn(thesis -> UiKit.progress(thesis.progress())).setHeader("Progres");
        grid.addColumn(thesis -> presenter.deadlineLabel(thesis.deadline())).setHeader("Tenggat");
        grid.addComponentColumn(thesis -> UiKit.thumb(thesis.coverPath())).setHeader("Foto");
        grid.addComponentColumn(this::thesisActions).setHeader("Aksi");
        grid.setHeight("360px");
        grid.asSingleSelect().addValueChangeListener(event -> {
            selected = event.getValue();
            renderDetail();
        });

        stats.setWidthFull();
        add(UiKit.pageTitle("Dashboard"), stats, UiKit.card(toolbar), UiKit.card(grid), detail);
    }

    private void reload() {
        all = thesisUseCase.listFor(user, LocalDate.now());
        renderStats();
        if (selected != null) {
            int selectedId = selected.id();
            selected = all.stream().filter(t -> t.id() == selectedId).findFirst().orElse(null);
        }
        applyFilters();
        renderDetail();
    }

    private void renderStats() {
        ThesisUseCase.Summary summary = thesisUseCase.summary(user, LocalDate.now());
        stats.removeAll();
        stats.addClassName("stats-row");
        stats.add(UiKit.statCard("Tugas akhir", summary.totalTheses()),
                UiKit.statCard("Sesi bimbingan", summary.totalSessions()),
                UiKit.statCard("Progres tertinggal", summary.behindTarget()),
                UiKit.statCard("Tenggat 30 hari", summary.nearDeadline()));
    }

    private void applyFilters() {
        String query = search.getValue() == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        String status = statusFilter.getValue();
        visible = all.stream()
                .filter(thesis -> query.isEmpty() || thesis.title().toLowerCase(Locale.ROOT).contains(query))
                .filter(thesis -> status == null || ALL_STATUS.equals(status) || thesis.status().name().equals(status))
                .sorted(comparatorFor(sortOrder.getValue()))
                .toList();
        grid.setItems(visible);
    }

    private static Comparator<Thesis> comparatorFor(String order) {
        if ("Tenggat terdekat".equals(order)) {
            return Comparator.comparing(Thesis::deadline, Comparator.nullsLast(Comparator.naturalOrder()));
        }
        if ("Progres terendah".equals(order)) {
            return Comparator.comparingInt(Thesis::progress);
        }
        return Comparator.comparing(Thesis::updatedAt).reversed();
    }

    private void renderDetail() {
        detail.removeAll();
        if (selected == null) {
            detail.add(UiKit.card(new Span("Pilih tugas akhir pada tabel untuk melihat bimbingan dan checklist revisi.")));
            return;
        }
        Thesis thesis = selected;
        detail.add(new H3(thesis.title()),
                UiKit.card(progressSection(thesis)),
                UiKit.card(bimbinganSection(thesis)),
                UiKit.card(checklistSection(thesis)));
    }

    private Component thesisActions(Thesis thesis) {
        HorizontalLayout row = new HorizontalLayout();
        if (!user.isAdmin()) {
            Button edit = new Button("Ubah", event ->
                    new ThesisDialog(thesisUseCase, storage, user, thesis, this::reload).open());
            edit.addClassName("btn-ghost");
            Button delete = new Button("Hapus", event -> new ConfirmDeleteDialog("tugas akhir", () ->
                    ViewSupport.attempt(() -> {
                        thesisUseCase.delete(user, thesis.id());
                        selected = null;
                        reload();
                    })).open());
            delete.addClassName("btn-ghost");
            row.add(edit, delete);
        }
        return row;
    }

    private Component progressSection(Thesis thesis) {
        Span info = new Span("Status: " + presenter.statusLabel(thesis.status())
                + " · Progres " + presenter.progressLabel(thesis.progress())
                + " (target minimal " + presenter.progressLabel(thesis.minProgress()) + ")"
                + (thesis.isBehindTarget() ? " · tertinggal" : ""));
        HorizontalLayout row = new HorizontalLayout(info);
        row.setAlignItems(FlexComponent.Alignment.END);
        if (!user.isAdmin()) {
            IntegerField progress = new IntegerField("Perbarui progres (%)");
            progress.setMin(0);
            progress.setMax(100);
            progress.setValue(thesis.progress());
            row.add(progress, new Button("Simpan progres", event -> ViewSupport.attempt(() -> {
                thesisUseCase.updateProgress(user, thesis.id(), ViewSupport.intValue(progress, "Progres"));
                reload();
            })));
        }
        return row;
    }

    private Component bimbinganSection(Thesis thesis) {
        HorizontalLayout head = new HorizontalLayout(new H4("Catatan Bimbingan"));
        head.setAlignItems(FlexComponent.Alignment.CENTER);
        if (!user.isAdmin()) {
            head.add(new Button("+ Catat bimbingan", event ->
                    new BimbinganDialog(bimbinganUseCase, storage, user, thesis.id(), this::renderDetail).open()));
        }
        Grid<Bimbingan> log = new Grid<>(Bimbingan.class, false);
        log.addColumn(item -> presenter.dateTimeLabel(item.createdAt())).setHeader("Waktu").setAutoWidth(true);
        log.addColumn(item -> presenter.bimbinganLabel(item)).setHeader("Sesi").setAutoWidth(true);
        log.addColumn(Bimbingan::note).setHeader("Catatan");
        log.addComponentColumn(this::bimbinganActions).setHeader("Bukti / Aksi");
        log.setItems(bimbinganUseCase.listForThesis(user, thesis.id()));
        log.setAllRowsVisible(true);
        return new VerticalLayout(head, log);
    }

    private Component bimbinganActions(Bimbingan item) {
        HorizontalLayout row = new HorizontalLayout();
        if (item.proofPath() != null) {
            Anchor proof = new Anchor("/uploads/" + item.proofPath(), "Lihat bukti");
            proof.setTarget("_blank");
            row.add(proof);
        }
        if (!user.isAdmin()) {
            row.add(new Button("Hapus", event -> new ConfirmDeleteDialog("catatan bimbingan", () ->
                    ViewSupport.attempt(() -> {
                        bimbinganUseCase.delete(user, item.id());
                        reload();
                    })).open()));
        }
        return row;
    }

    private Component checklistSection(Thesis thesis) {
        HorizontalLayout head = new HorizontalLayout(new H4("Checklist Revisi"));
        head.setAlignItems(FlexComponent.Alignment.CENTER);
        if (!user.isAdmin()) {
            head.add(new Button("✨ Saran AI", event -> new AiSuggestionDialog(thesisAiUseCase, taskUseCase,
                    user, thesis.id(), this::renderDetail).open()));
        }
        VerticalLayout box = new VerticalLayout(head);
        box.setPadding(false);

        List<RevisionTask> tasks = taskUseCase.listForThesis(user, thesis.id());
        if (tasks.isEmpty()) {
            box.add(new Span("Belum ada tugas revisi."));
        }
        for (RevisionTask task : tasks) {
            String label = task.source() == TaskSource.AI ? task.title() + " (AI)" : task.title();
            Checkbox done = new Checkbox(label, task.done());
            done.setEnabled(!user.isAdmin());
            done.addValueChangeListener(event -> ViewSupport.attempt(() ->
                    taskUseCase.toggle(user, task.id(), event.getValue())));
            box.add(done);
        }

        if (!user.isAdmin()) {
            TextField newTask = new TextField();
            newTask.setPlaceholder("Tambah tugas revisi manual");
            newTask.setWidth("360px");
            Button add = new Button("Tambah", event -> ViewSupport.attempt(() -> {
                taskUseCase.add(user, thesis.id(), newTask.getValue(), TaskSource.MANUAL);
                renderDetail();
            }));
            box.add(new HorizontalLayout(newTask, add));
        }
        return box;
    }
}
