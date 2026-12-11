package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import org.delcom.ifs25046springbootbimbingan.adapter.storage.FileStorage;

/** Komponen unggah gambar (PNG/JPEG/WebP, maks 5 MB) yang disimpan lewat FileStorage saat formulir disimpan. */
public class ImageUpload extends VerticalLayout {
    private static final int MAX_BYTES = 5 * 1024 * 1024;

    private final MemoryBuffer buffer = new MemoryBuffer();
    private final Upload upload = new Upload(buffer);
    private String mimeType;
    private long size;

    public ImageUpload(String label) {
        setPadding(false);
        setSpacing(false);
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/webp");
        upload.setMaxFileSize(MAX_BYTES);
        upload.setMaxFiles(1);
        upload.addSucceededListener(event -> {
            mimeType = event.getMIMEType();
            size = event.getContentLength();
        });
        upload.addFileRejectedListener(event -> clear());
        upload.addFileRemovedListener(event -> clear());
        add(new Span(label), upload);
    }

    public boolean hasFile() {
        return mimeType != null && size > 0;
    }

    /** Menyimpan berkas yang diunggah dan mengembalikan nama berkas di folder uploads. */
    public String save(FileStorage storage) {
        return storage.save(buffer.getInputStream(), mimeType, size);
    }

    private void clear() {
        mimeType = null;
        size = 0;
    }
}
