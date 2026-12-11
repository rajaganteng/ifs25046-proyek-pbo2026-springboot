package org.delcom.ifs25046springbootbimbingan.domain.entity;

import java.time.LocalDateTime;

/** Item checklist revisi, bisa dibuat manual atau dari saran AI. */
public record RevisionTask(
        int id,
        int thesisId,
        String title,
        TaskSource source,
        boolean done,
        LocalDateTime createdAt
) {
}
