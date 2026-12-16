package com.wms.client;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FormValidatorTest {

    @Test
    void loginFormAcceptsFilledFields() {
        assertTrue(FormValidator.validateLogin("alex", "passw1234").isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void loginFormRejectsMissingLogin(String login) {
        assertTrue(FormValidator.validateLogin(login, "passw1234").isPresent());
    }

    @ParameterizedTest
    @NullAndEmptySource
    void loginFormRejectsMissingPassword(String password) {
        assertTrue(FormValidator.validateLogin("alex", password).isPresent());
    }

    // ---- add bin form ----

    @Test
    void binFormAcceptsFilledFields() {
        assertTrue(FormValidator.validateNewBin("N05", "Nexus", "10", "20").isEmpty());
    }

    @Test
    void binFormAcceptsSpacesAroundNumbers() {
        assertTrue(FormValidator.validateNewBin("N05", "Nexus", " 10 ", "20 ").isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void binFormRejectsMissingId(String id) {
        assertEquals("Enter a bin ID.", FormValidator.validateNewBin(id, "Nexus", "10", "20").orElseThrow());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void binFormRejectsMissingLocation(String location) {
        assertEquals("Enter a location.", FormValidator.validateNewBin("N05", location, "10", "20").orElseThrow());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ten", "1.5", "10m"})
    void binFormRejectsBadX(String x) {
        assertTrue(FormValidator.validateNewBin("N05", "Nexus", x, "20").isPresent());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ten", "1.5"})
    void binFormRejectsBadY(String y) {
        assertTrue(FormValidator.validateNewBin("N05", "Nexus", "10", y).isPresent());
    }
}
