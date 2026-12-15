package com.wms.client;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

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
}
