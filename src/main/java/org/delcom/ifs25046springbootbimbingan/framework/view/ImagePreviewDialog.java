package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Image;

/** Modal zoom gambar (cover/bukti). TODO: tombol zoom 1.0x ↔ 1.8x. */
public class ImagePreviewDialog extends Dialog {

    public ImagePreviewDialog(String imageUrl) {
        add(new Image(imageUrl, "Pratinjau gambar"));
        getFooter().add(new Button("Tutup", event -> close()));
    }
}
