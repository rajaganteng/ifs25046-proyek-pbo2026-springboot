package org.delcom.ifs25046springbootbimbingan.domain.entity;

public enum ThesisStatus {
    BIMBINGAN,
    REVISI,
    SIDANG,
    SELESAI;

    public String label() {
        return switch (this) {
            case BIMBINGAN -> "Bimbingan";
            case REVISI -> "Revisi";
            case SIDANG -> "Sidang";
            case SELESAI -> "Selesai";
        };
    }
}
