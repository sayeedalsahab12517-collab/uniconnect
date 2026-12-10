package com.uniconnect.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {
    @Test
    void correctPasswordVerifies() {
        String stored = PasswordHasher.hash("Demo@1234");
        assertTrue(PasswordHasher.verify("Demo@1234", stored));
    }

    @Test
    void wrongPasswordIsRejected() {
        String stored = PasswordHasher.hash("Demo@1234");
        assertFalse(PasswordHasher.verify("demo@1234", stored));
    }

    @Test
    void samePasswordGetsADifferentSaltEachTime() {
        assertNotEquals(PasswordHasher.hash("Demo@1234"), PasswordHasher.hash("Demo@1234"));
    }

    @Test
    void storedFormatNeverContainsThePlainPassword() {
        String stored = PasswordHasher.hash("Secret#Pass9");
        assertTrue(stored.startsWith("pbkdf2$"));
        assertFalse(stored.contains("Secret#Pass9"));
    }

    @Test
    void malformedStoredHashIsRejectedWithoutAnException() {
        assertFalse(PasswordHasher.verify("x", "not-a-hash"));
        assertFalse(PasswordHasher.verify("x", "pbkdf2$abc$!!$!!"));
    }
}
