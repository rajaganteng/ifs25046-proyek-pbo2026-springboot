package org.delcom.ifs25046springbootbimbingan.domain.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Tugas akhir (padanan entitas Medicine pada contoh). */
public record Thesis(
        int id,
        int userId,
        String title,
        String category,
        String supervisor,
        int progress,
        int minProgress,
        ThesisStatus status,
        LocalDate deadline,
        String coverPath,
        LocalDateTime updatedAt
) {
    /** Progres di bawah target minimal (padanan "stok menipis"). */
    public boolean isBehindTarget() {
        return progress < minProgress;
    }

    /** Tenggat dalam 30 hari ke depan (padanan "mendekati kedaluwarsa"). */
    public boolean isNearDeadline(LocalDate today) {
        return deadline != null && !deadline.isBefore(today) && !deadline.isAfter(today.plusDays(30));
    }
}
