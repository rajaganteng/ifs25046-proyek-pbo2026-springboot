package org.delcom.ifs25046springbootbimbingan;

import org.delcom.ifs25046springbootbimbingan.domain.entity.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class DomainEntityTests {

    private static Thesis thesis(int progress, int minProgress, LocalDate deadline) {
        return new Thesis(1, 1, "Judul", "AI", "Dr. Dosen", progress, minProgress,
                ThesisStatus.BIMBINGAN, deadline, null, LocalDateTime.now());
    }

    @Test
    void behindTargetWhenProgressBelowMinimum() {
        assertTrue(thesis(20, 40, null).isBehindTarget());
        assertFalse(thesis(40, 40, null).isBehindTarget());
    }

    @Test
    void nearDeadlineWithinThirtyDaysInclusive() {
        LocalDate today = LocalDate.of(2026, 12, 10);
        assertTrue(thesis(0, 0, today).isNearDeadline(today));
        assertTrue(thesis(0, 0, today.plusDays(30)).isNearDeadline(today));
        assertFalse(thesis(0, 0, today.plusDays(31)).isNearDeadline(today));
        assertFalse(thesis(0, 0, today.minusDays(1)).isNearDeadline(today));
        assertFalse(thesis(0, 0, null).isNearDeadline(today));
    }

    @Test
    void labelsAreIndonesian() {
        assertEquals("Mahasiswa", Role.USER.label());
        assertEquals("Dosen / Koordinator", Role.ADMIN.label());
        assertEquals("Bimbingan", ThesisStatus.BIMBINGAN.label());
        assertEquals("Revisi", ThesisStatus.REVISI.label());
        assertEquals("Sidang", ThesisStatus.SIDANG.label());
        assertEquals("Selesai", ThesisStatus.SELESAI.label());
        assertEquals("Tatap muka", BimbinganType.TATAP_MUKA.label());
        assertEquals("Daring", BimbinganType.DARING.label());
    }

    @Test
    void userMutatorsAndRoleFlag() {
        User admin = new User(1, "admin", "h", "Admin", Role.ADMIN, null);
        assertTrue(admin.isAdmin());
        User student = TestFixtures.user(2, Role.USER);
        assertFalse(student.isAdmin());
        student.changeFullName("Baru");
        student.changePasswordHash("h2");
        student.changePhotoPath("a.png");
        assertEquals("Baru", student.getFullName());
        assertEquals("h2", student.getPasswordHash());
        assertEquals("a.png", student.getPhotoPath());
    }
}
