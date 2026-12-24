package com.supportdesk.common.validation;

/**
 * The single definition of the password policy, used by every request DTO:
 * 8 to 72 characters (72 is BCrypt's limit), at least one letter and one number.
 * The frontend (js/validators.js) mirrors this rule for instant feedback.
 */
public final class PasswordRules {

    public static final String REGEX = "^(?=.*[A-Za-z])(?=.*\\d).{8,72}$";
    public static final String MESSAGE =
            "Password must be 8-72 characters and contain at least one letter and one number.";

    private PasswordRules() {
    }
}
