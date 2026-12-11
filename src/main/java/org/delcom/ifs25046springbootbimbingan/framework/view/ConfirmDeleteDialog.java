package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;

/** Dialog konfirmasi sebelum menghapus tugas akhir atau catatan bimbingan. */
public class ConfirmDeleteDialog extends Dialog {

    public ConfirmDeleteDialog(String target, Runnable onConfirm) {
        setHeaderTitle("Hapus " + target + "?");
        add(new Span("Tindakan ini tidak dapat dibatalkan."));
        getFooter().add(new Button("Batal", event -> close()),
                new Button("Hapus", event -> {
                    onConfirm.run();
                    close();
                }));
    }
}
