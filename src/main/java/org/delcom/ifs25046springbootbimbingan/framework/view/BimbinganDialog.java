package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import org.delcom.ifs25046springbootbimbingan.adapter.storage.FileStorage;
import org.delcom.ifs25046springbootbimbingan.domain.entity.BimbinganType;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.usecase.BimbinganUseCase;

import java.util.List;

/** Formulir mencatat sesi bimbingan beserta bukti opsional. */
public class BimbinganDialog extends Dialog {

    public BimbinganDialog(BimbinganUseCase bimbinganUseCase, FileStorage storage, User user, int thesisId,
                           Runnable onSaved) {
        setHeaderTitle("Catat Bimbingan");
        setWidth("520px");

        Select<BimbinganType> type = new Select<>();
        type.setLabel("Jenis bimbingan");
        type.setItems(List.of(BimbinganType.values()));
        type.setItemLabelGenerator(BimbinganType::label);
        type.setValue(BimbinganType.TATAP_MUKA);
        IntegerField duration = new IntegerField("Durasi (menit)");
        duration.setMin(1);
        duration.setValue(60);
        TextArea note = new TextArea("Catatan progres");
        note.setWidthFull();
        ImageUpload proof = new ImageUpload("Bukti (opsional)");

        FormLayout form = new FormLayout();
        form.add(type, duration, note, proof);
        add(form);

        Button save = new Button("Simpan", event -> ViewSupport.attempt(() -> {
            String proofPath = proof.hasFile() ? proof.save(storage) : null;
            bimbinganUseCase.record(user, thesisId, type.getValue(),
                    ViewSupport.intValue(duration, "Durasi"), note.getValue(), proofPath);
            Notification.show("Catatan bimbingan tersimpan");
            close();
            onSaved.run();
        }));
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        getFooter().add(new Button("Batal", event -> close()), save);
    }
}
