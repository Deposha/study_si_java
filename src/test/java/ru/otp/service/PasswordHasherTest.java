package ru.otp.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {
    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void verifiesMatchingValue() {
        String hash = hasher.hash("secret123");

        assertTrue(hasher.matches("secret123", hash));
        assertFalse(hasher.matches("wrong", hash));
    }
}
