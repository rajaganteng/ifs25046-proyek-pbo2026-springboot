package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

/** Tempat mendaftarkan indikator loading global (ProgressBar async untuk fitur AI). */
@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {

    @Override
    public void serviceInit(ServiceInitEvent event) {
        // TODO: pasang indikator loading saat permintaan AI berjalan (lihat §5 dokumen).
    }
}
