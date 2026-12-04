package it.echoeswar.management.security.auth.password;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.regex.Pattern;

@Component
public class PasswordPolicy {

    private static final int MINIMUM_PASSWORD_LENGTH = 12;
    private static final int MAXIMUM_BCRYPT_PASSWORD_BYTES = 72;
    private static final Pattern SPECIAL_CHARACTER = Pattern.compile("[\\p{P}\\p{S}]");

    /**
     * Validates a password before it is stored or changed.
     */
    public void validateForRegistration(String rawPassword) {
        validateNotBlank(rawPassword);

        if (rawPassword.codePointCount(0, rawPassword.length()) < MINIMUM_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must contain at least 12 characters."
            );
        }

        boolean hasUppercase = false;
        boolean hasLowercase = false;
        boolean hasDigit = false;

        for (int offset = 0; offset < rawPassword.length(); ) {
            int codePoint = rawPassword.codePointAt(offset);
            if (Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint)) {
                throw new IllegalArgumentException("Password must not contain whitespace.");
            }
            hasUppercase |= Character.isUpperCase(codePoint);
            hasLowercase |= Character.isLowerCase(codePoint);
            hasDigit |= Character.isDigit(codePoint);
            offset += Character.charCount(codePoint);
        }

        if (!hasUppercase) {
            throw new IllegalArgumentException("Password must contain at least one uppercase letter.");
        }
        if (!hasLowercase) {
            throw new IllegalArgumentException("Password must contain at least one lowercase letter.");
        }
        if (!hasDigit) {
            throw new IllegalArgumentException("Password must contain at least one number.");
        }
        if (!SPECIAL_CHARACTER.matcher(rawPassword).find()) {
            throw new IllegalArgumentException("Password must contain at least one special character.");
        }

        validateBcryptLength(rawPassword);
    }

    /**
     * Validates a password before it is passed to BCrypt for authentication.
     */
    public void validateForAuthentication(String rawPassword) {
        validateNotBlank(rawPassword);
        validateBcryptLength(rawPassword);
    }

    private void validateNotBlank(String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new IllegalArgumentException(
                    "Password must not be blank."
            );
        }
    }

    private void validateBcryptLength(String rawPassword) {
        byte[] passwordBytes = rawPassword.getBytes(StandardCharsets.UTF_8);

        try {
            if (passwordBytes.length > MAXIMUM_BCRYPT_PASSWORD_BYTES) {
                throw new IllegalArgumentException(
                        "Password must not exceed 72 UTF-8 bytes."
                );
            }
        } finally {
            Arrays.fill(passwordBytes, (byte) 0);
        }
    }
}
