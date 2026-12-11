package org.delcom.ifs25046springbootbimbingan.adapter.presenter;

import org.delcom.ifs25046springbootbimbingan.domain.entity.Bimbingan;
import org.delcom.ifs25046springbootbimbingan.domain.entity.ThesisStatus;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisUseCase;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Mengubah data domain menjadi teks siap tampil (label, format tanggal, kartu ringkasan). */
public class ThesisPresenter {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("id-ID"));

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.forLanguageTag("id-ID"));

    public String statusLabel(ThesisStatus status) {
        return status.label();
    }

    public String progressLabel(int progress) {
        return progress + "%";
    }

    public String dateTimeLabel(LocalDateTime value) {
        return value.format(DATE_TIME_FORMAT);
    }

    public String deadlineLabel(LocalDate deadline) {
        return deadline == null ? "-" : deadline.format(DATE_FORMAT);
    }

    public String bimbinganLabel(Bimbingan item) {
        return item.type().label() + " · " + item.durationMinutes() + " menit";
    }

    /** Baris kartu ringkasan dashboard: label dan nilai. */
    public List<String> summaryCards(ThesisUseCase.Summary summary) {
        return List.of(
                "Total Tugas Akhir: " + summary.totalTheses(),
                "Total Sesi Bimbingan: " + summary.totalSessions(),
                "Progres Tertinggal: " + summary.behindTarget(),
                "Mendekati Tenggat (≤ 30 hari): " + summary.nearDeadline());
    }
}
