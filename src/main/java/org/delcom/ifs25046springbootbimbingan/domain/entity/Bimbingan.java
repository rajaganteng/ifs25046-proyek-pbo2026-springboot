package org.delcom.ifs25046springbootbimbingan.domain.entity;

import java.time.LocalDateTime;

/** Catatan sesi bimbingan (padanan StockMovement). */
public record Bimbingan(
        int id,
        int thesisId,
        int userId,
        BimbinganType type,
        int durationMinutes,
        String note,
        String proofPath,
        LocalDateTime createdAt
) {
}
