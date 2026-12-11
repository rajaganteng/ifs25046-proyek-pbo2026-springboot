package org.delcom.ifs25046springbootbimbingan.domain.entity;

/** Hasil saran AI sebelum disimpan (padanan saran pengadaan obat). */
public record AiSuggestion(String title, String category, int suggestedDays, String reason) {
}
