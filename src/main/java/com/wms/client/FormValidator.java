package com.wms.client;

import com.wms.common.Bin;

import java.util.Optional;

/**
 * Checks done in the client BEFORE sending anything. Only things that are about the
 * form itself (empty fields, "repeat password"). Rules about what a good login or
 * password is belong to the server, which is the only place that cannot be bypassed.
 * Each method returns an error message for the user, or empty if the form can be sent.
 */
public final class FormValidator {

    private FormValidator() {
    }

    public static Optional<String> validateRegistration(String login, String password, String confirmation) {
        if (login == null || login.isBlank()) {
            return Optional.of("Enter a login.");
        }
        if (password == null || password.isEmpty()) {
            return Optional.of("Enter a password.");
        }
        if (!password.equals(confirmation)) {
            return Optional.of("Passwords do not match.");
        }
        return Optional.empty();
    }

    public static Optional<String> validateLogin(String login, String password) {
        if (login == null || login.isBlank()) {
            return Optional.of("Enter a login.");
        }
        if (password == null || password.isEmpty()) {
            return Optional.of("Enter a password.");
        }
        return Optional.empty();
    }

    /** x and y come from text fields, so here we only check they are whole numbers */
    public static Optional<String> validateNewBin(String id, String location, String x, String y) {
        if (id == null || id.isBlank()) {
            return Optional.of("Enter a bin ID.");
        }
        // same rule as the server, so a typo is caught before the request
        if (!Bin.isValidId(id)) {
            return Optional.of(Bin.ID_RULE);
        }
        if (location == null || location.isBlank()) {
            return Optional.of("Enter a location.");
        }
        if (!isWholeNumber(x)) {
            return Optional.of("X must be a whole number.");
        }
        if (!isWholeNumber(y)) {
            return Optional.of("Y must be a whole number.");
        }
        return Optional.empty();
    }

    /** maxDescription comes from the server's limit, so both sides use the same number */
    public static Optional<String> validateReport(String binId, String description, int maxDescription) {
        if (binId == null || binId.isBlank()) {
            return Optional.of("Enter a bin ID.");
        }
        // same rule as the server, so a typo is caught before the request
        if (!Bin.isValidId(binId)) {
            return Optional.of(Bin.ID_RULE);
        }
        if (description != null && description.trim().length() > maxDescription) {
            return Optional.of("Description must be at most " + maxDescription + " characters.");
        }
        return Optional.empty();
    }

    private static boolean isWholeNumber(String text) {
        if (text == null) {
            return false;
        }
        try {
            Integer.parseInt(text.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
