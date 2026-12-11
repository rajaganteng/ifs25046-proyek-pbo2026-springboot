package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextArea;
import org.delcom.ifs25046springbootbimbingan.domain.entity.AiSuggestion;
import org.delcom.ifs25046springbootbimbingan.domain.entity.RevisionTask;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.exception.DomainException;
import org.delcom.ifs25046springbootbimbingan.usecase.RevisionTaskUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisAiUseCase;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Alur AI di UI: prompt -> panggilan AI di thread terpisah (ProgressBar tampil) -> preview ->
 * pengguna memilih -> simpan ke checklist. Hasil dikembalikan ke UI lewat UI.access().
 */
public class AiSuggestionDialog extends Dialog {
    private final ThesisAiUseCase aiUseCase;
    private final RevisionTaskUseCase taskUseCase;
    private final User user;
    private final int thesisId;
    private final Runnable onSaved;

    private final TextArea prompt = new TextArea("Catatan revisi dari dosen");
    private final Button generate = new Button("Minta saran AI");
    private final Button save = new Button("Simpan yang dipilih");
    private final ProgressBar progress = new ProgressBar();
    private final VerticalLayout preview = new VerticalLayout();
    private final VerticalLayout checklist = new VerticalLayout();
    private final List<AiSuggestion> suggestions = new ArrayList<>();
    private final List<Checkbox> choices = new ArrayList<>();

    public AiSuggestionDialog(ThesisAiUseCase aiUseCase, RevisionTaskUseCase taskUseCase, User user, int thesisId,
                              Runnable onSaved) {
        this.onSaved = onSaved;
        this.aiUseCase = aiUseCase;
        this.taskUseCase = taskUseCase;
        this.user = user;
        this.thesisId = thesisId;

        setHeaderTitle("Checklist Revisi dengan AI");
        setWidth("640px");
        prompt.setWidthFull();
        prompt.setPlaceholder("Contoh: Dosen minta bab 3 diperjelas metodologi dan menambah referensi jurnal.");
        progress.setIndeterminate(true);
        progress.setVisible(false);
        save.setEnabled(false);

        generate.addClickListener(event -> generateSuggestions());
        save.addClickListener(event -> saveSelected());

        add(new Span("AI hanya memberi saran. Anda yang memutuskan tugas mana yang disimpan."),
                prompt, generate, progress, preview, new H4("Checklist saat ini"), checklist);
        getFooter().add(save, new Button("Tutup", event -> close()));
        refreshChecklist();
    }

    private void generateSuggestions() {
        String text = prompt.getValue();
        UI ui = UI.getCurrent();
        generate.setEnabled(false);
        progress.setVisible(true);
        preview.removeAll();
        suggestions.clear();
        choices.clear();
        save.setEnabled(false);

        CompletableFuture.supplyAsync(() -> aiUseCase.generateSuggestions(user, thesisId, text))
                .whenComplete((result, error) -> ui.access(() -> {
                    progress.setVisible(false);
                    generate.setEnabled(true);
                    if (error != null) {
                        Notification.show(errorMessage(error));
                    } else {
                        showPreview(result);
                    }
                }));
    }

    private void showPreview(List<AiSuggestion> result) {
        suggestions.addAll(result);
        for (AiSuggestion item : result) {
            Checkbox box = new Checkbox(item.category() + ": " + item.title()
                    + " (" + item.suggestedDays() + " hari) — " + item.reason(), true);
            choices.add(box);
            preview.add(box);
        }
        save.setEnabled(!suggestions.isEmpty());
    }

    private void saveSelected() {
        List<AiSuggestion> selected = new ArrayList<>();
        for (int i = 0; i < choices.size(); i++) {
            if (choices.get(i).getValue()) {
                selected.add(suggestions.get(i));
            }
        }
        if (selected.isEmpty()) {
            Notification.show("Pilih minimal satu saran");
            return;
        }
        try {
            List<RevisionTask> saved = aiUseCase.apply(user, thesisId, selected);
            Notification.show(saved.size() + " tugas disimpan ke checklist");
            preview.removeAll();
            choices.clear();
            suggestions.clear();
            save.setEnabled(false);
            refreshChecklist();
            onSaved.run();
        } catch (DomainException ex) {
            Notification.show(ex.getMessage());
        }
    }

    private void refreshChecklist() {
        checklist.removeAll();
        List<RevisionTask> tasks = taskUseCase.listForThesis(user, thesisId);
        if (tasks.isEmpty()) {
            checklist.add(new Span("Belum ada tugas revisi."));
        }
        for (RevisionTask task : tasks) {
            checklist.add(new Span((task.done() ? "✅ " : "⬜ ") + task.title()));
        }
    }

    /** Pesan ramah untuk pengguna; error tak terduga tidak membocorkan detail internal. */
    static String errorMessage(Throwable error) {
        Throwable cause = error instanceof CompletionException && error.getCause() != null
                ? error.getCause() : error;
        if (cause instanceof DomainException) {
            return cause.getMessage();
        }
        return "Gagal memanggil layanan AI. Periksa konfigurasi OPENAI_* dan koneksi.";
    }
}
