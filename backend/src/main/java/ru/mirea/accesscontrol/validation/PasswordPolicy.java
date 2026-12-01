package ru.mirea.accesscontrol.validation;

public final class PasswordPolicy {
    private PasswordPolicy() {
    }

    public static boolean isValid(String password) {
        if (password == null || password.codePointCount(0, password.length()) < 8) {
            return false;
        }
        boolean hasLower = false;
        boolean hasUpper = false;
        boolean hasDigit = false;
        for (char character : password.toCharArray()) {
            if (character >= 'a' && character <= 'z') {
                hasLower = true;
            }
            if (character >= 'A' && character <= 'Z') {
                hasUpper = true;
            }
            if (character >= '0' && character <= '9') {
                hasDigit = true;
            }
            if (character == '\n' || character == '\r' || character == '\u0085'
                    || character == '\u2028' || character == '\u2029') {
                return false;
            }
        }
        return hasLower && hasUpper && hasDigit;
    }
}
