package com.wms.client;

import com.wms.common.Bin;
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
    @ValueSource(strings = {" "})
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
        assertTrue(FormValidator.validateNewBin("N105", "Nexus", "10", "20").isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void binFormRejectsMissingId(String id) {
        assertEquals("Enter a bin ID.", FormValidator.validateNewBin(id, "Nexus", "10", "20").orElseThrow());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ten", "1.5"})
    void binFormRejectsBadX(String x) {
        assertTrue(FormValidator.validateNewBin("N105", "Nexus", x, "20").isPresent());
    }

    @Test
    void binFormRejectsBadIdFormat() {
        assertEquals(Bin.ID_RULE, FormValidator.validateNewBin("N05", "Nexus", "10", "20").orElseThrow());
    }

    @Test
    void reportFormRejectsBadIdFormat() {
        assertEquals(Bin.ID_RULE, FormValidator.validateReport("N05", "", 500).orElseThrow());
    }
}
