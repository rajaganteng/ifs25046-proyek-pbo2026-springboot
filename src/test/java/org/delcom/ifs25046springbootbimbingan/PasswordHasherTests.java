package org.delcom.ifs25046springbootbimbingan;

import org.delcom.ifs25046springbootbimbingan.framework.auth.BcryptPasswordHasher;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTests {

    @Test
    void bcryptIsSaltedAndVerifies() {
        var hasher = new BcryptPasswordHasher();
        String first = hasher.hash("rahasia123");
        String second = hasher.hash("rahasia123");
        assertNotEquals(first, second, "salt acak: hash harus berbeda");
        assertEquals(60, first.length());
        assertTrue(hasher.matches("rahasia123", first));
        assertFalse(hasher.matches("salah", first));
    }
}
