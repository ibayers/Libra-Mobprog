package com.example.libra.logic;

import static org.junit.Assert.assertEquals;

import com.example.libra.logic.AuthValidator.Error;

import org.junit.Test;

public class AuthValidatorTest {
    @Test
    public void emailRejectsMissingAtAndSpaces() {
        assertEquals(Error.EMAIL, AuthValidator.email("alex.morganlibra.app"));
        assertEquals(Error.EMAIL, AuthValidator.email("a b@libra.app"));
        assertEquals(Error.EMAIL, AuthValidator.email("alex@libra"));
        assertEquals(Error.NONE, AuthValidator.email("alex.morgan@libra.app"));
    }

    @Test
    public void blankFieldsReportRequiredBeforeFormat() {
        assertEquals(Error.REQUIRED, AuthValidator.email("  "));
        assertEquals(Error.REQUIRED, AuthValidator.password(""));
        assertEquals(Error.REQUIRED, AuthValidator.name(null));
    }

    @Test
    public void passwordNeedsEightCharacters() {
        assertEquals(Error.PASSWORD_SHORT, AuthValidator.password("secret7"));
        assertEquals(Error.NONE, AuthValidator.password("secret78"));
    }

    @Test
    public void registrationReportsFirstErrorInFieldOrder() {
        assertEquals(Error.MISMATCH, AuthValidator.registration("Alex", "a@b.co", "secret78", "secret79", true));
        assertEquals(Error.TERMS, AuthValidator.registration("Alex", "a@b.co", "secret78", "secret78", false));
        assertEquals(Error.REQUIRED, AuthValidator.registration("", "bad", "x", "y", false));
        assertEquals(Error.NONE, AuthValidator.registration("Alex", "a@b.co", "secret78", "secret78", true));
    }
}
