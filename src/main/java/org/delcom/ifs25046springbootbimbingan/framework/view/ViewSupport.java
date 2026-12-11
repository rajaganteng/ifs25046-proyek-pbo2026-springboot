package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.textfield.IntegerField;
import org.delcom.ifs25046springbootbimbingan.domain.exception.ValidationException;
import org.delcom.ifs25046springbootbimbingan.domain.exception.DomainException;

/** Helper bersama untuk view: menampilkan pesan error dari usecase dan membaca nilai angka wajib. */
final class ViewSupport {

    private ViewSupport() {
    }

    /** Menjalankan aksi UI; error bisnis ditampilkan sebagai notifikasi, bukan halaman error. */
    static void attempt(Runnable action) {
        try {
            action.run();
        } catch (DomainException | IllegalArgumentException ex) {
            Notification.show(ex.getMessage());
        }
    }

    static int intValue(IntegerField field, String label) {
        Integer value = field.getValue();
        if (value == null) {
            throw new ValidationException(label + " harus diisi");
        }
        return value;
    }
}
