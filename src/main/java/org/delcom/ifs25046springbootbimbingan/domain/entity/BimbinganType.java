package org.delcom.ifs25046springbootbimbingan.domain.entity;

public enum BimbinganType {
    TATAP_MUKA,
    DARING;

    public String label() {
        return this == TATAP_MUKA ? "Tatap muka" : "Daring";
    }
}
