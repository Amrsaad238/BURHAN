package com.burhan.app.data.auth

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {
    private val salt = ByteArray(16) { it.toByte() }

    @Test
    fun sameInputGivesSameHash() {
        val a = PasswordHasher.hash("correct-horse".toCharArray(), salt)
        val b = PasswordHasher.hash("correct-horse".toCharArray(), salt)
        assertArrayEquals(a, b)
        assertEquals(32, a.size)
    }

    @Test
    fun differentSaltGivesDifferentHash() {
        val a = PasswordHasher.hash("correct-horse".toCharArray(), salt)
        val b = PasswordHasher.hash("correct-horse".toCharArray(), ByteArray(16) { 9 })
        assertFalse(a.contentEquals(b))
    }

    @Test
    fun verifyAcceptsRightAndRejectsWrongPassword() {
        val expected = PasswordHasher.hash("correct-horse".toCharArray(), salt)
        assertTrue(PasswordHasher.verify("correct-horse".toCharArray(), salt, expected))
        assertFalse(PasswordHasher.verify("wrong-horse".toCharArray(), salt, expected))
    }

    @Test
    fun saltsAreRandom() {
        assertNotEquals(PasswordHasher.newSalt().toList(), PasswordHasher.newSalt().toList())
    }
}

class AuthValidatorTest {
    @Test
    fun normalizesEmail() {
        assertEquals("a@b.com", AuthValidator.normalizeEmail("  A@B.com "))
    }

    @Test
    fun emailValidation() {
        assertTrue(AuthValidator.isEmailValid("ahmed.m@example.com"))
        assertFalse(AuthValidator.isEmailValid("ahmed@"))
        assertFalse(AuthValidator.isEmailValid("ahmed@example"))
        assertFalse(AuthValidator.isEmailValid("no spaces@example.com"))
    }

    @Test
    fun registrationRules() {
        assertEquals(AuthError.NameEmpty, AuthValidator.validateRegistration(" ", "a@b.com", "12345678", "12345678"))
        assertEquals(AuthError.EmailInvalid, AuthValidator.validateRegistration("Ali", "bad", "12345678", "12345678"))
        assertEquals(AuthError.PasswordShort, AuthValidator.validateRegistration("Ali", "a@b.com", "1234567", "1234567"))
        assertEquals(AuthError.PasswordMismatch, AuthValidator.validateRegistration("Ali", "a@b.com", "12345678", "12345679"))
        assertNull(AuthValidator.validateRegistration("Ali", "a@b.com", "12345678", "12345678"))
    }

    @Test
    fun loginRules() {
        assertEquals(AuthError.EmailInvalid, AuthValidator.validateLogin("bad", "x"))
        assertEquals(AuthError.PasswordEmpty, AuthValidator.validateLogin("a@b.com", ""))
        assertNull(AuthValidator.validateLogin("a@b.com", "x"))
    }
}
