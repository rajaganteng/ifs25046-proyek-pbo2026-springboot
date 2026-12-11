package org.delcom.ifs25046springbootbimbingan.domain.entity;

public enum Role {
    ADMIN,
    USER;

    /** ADMIN = dosen/koordinator TA (pemantauan read-only); USER = mahasiswa. */
    public String label() {
        return this == ADMIN ? "Dosen / Koordinator" : "Mahasiswa";
    }
}
