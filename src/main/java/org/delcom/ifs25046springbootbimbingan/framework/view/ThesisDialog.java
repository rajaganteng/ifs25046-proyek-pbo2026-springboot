package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import org.delcom.ifs25046springbootbimbingan.adapter.storage.FileStorage;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Thesis;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisUseCase;

/** Formulir tambah (existing = null) atau ubah tugas akhir. */
public class ThesisDialog extends Dialog {

    public ThesisDialog(ThesisUseCase thesisUseCase, FileStorage storage, User user, Thesis existing,
                        Runnable onSaved) {
        setHeaderTitle(existing == null ? "Tugas Akhir Baru" : "Ubah Tugas Akhir");
        setWidth("560px");

        TextField title = new TextField("Judul tugas akhir");
        title.setWidthFull();
        title.setValue(existing == null ? "" : existing.title());
        TextField category = new TextField("Bidang / kategori");
        category.setValue(existing == null ? "" : existing.category());
        TextField supervisor = new TextField("Dosen pembimbing");
        supervisor.setValue(existing == null ? "" : existing.supervisor());
        IntegerField progress = new IntegerField("Progres (%)");
        progress.setMin(0);
        progress.setMax(100);
        progress.setValue(existing == null ? 0 : existing.progress());
        IntegerField minProgress = new IntegerField("Target minimal (%)");
        minProgress.setMin(0);
        minProgress.setMax(100);
        minProgress.setValue(existing == null ? 0 : existing.minProgress());
        DatePicker deadline = new DatePicker("Tenggat");
        deadline.setValue(existing == null ? null : existing.deadline());
        ImageUpload cover = new ImageUpload("Gambar sampul (opsional)");

        FormLayout form = new FormLayout();
        form.add(title, category, supervisor, progress, minProgress, deadline, cover);
        add(form);

        Button save = new Button("Simpan", event -> ViewSupport.attempt(() -> {
            String coverPath = existing == null ? null : existing.coverPath();
            if (cover.hasFile()) {
                coverPath = cover.save(storage);
            }
            if (existing == null) {
                thesisUseCase.create(user, title.getValue(), category.getValue(), supervisor.getValue(),
                        ViewSupport.intValue(progress, "Progres"),
                        ViewSupport.intValue(minProgress, "Target minimal"),
                        deadline.getValue(), coverPath);
            } else {
                thesisUseCase.update(user, new Thesis(existing.id(), existing.userId(), title.getValue(),
                        category.getValue(), supervisor.getValue(),
                        ViewSupport.intValue(progress, "Progres"),
                        ViewSupport.intValue(minProgress, "Target minimal"),
                        existing.status(), deadline.getValue(), coverPath, existing.updatedAt()));
            }
            Notification.show("Tugas akhir disimpan");
            close();
            onSaved.run();
        }));
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        getFooter().add(new Button("Batal", event -> close()), save);
    }
}
