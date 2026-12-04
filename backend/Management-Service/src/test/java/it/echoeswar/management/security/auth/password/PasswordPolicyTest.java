package it.echoeswar.management.security.auth.password;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy();

    @Test
    void acceptsTwelveCharactersWithEveryRequiredCharacterType() {
        assertDoesNotThrow(() -> policy.validateForRegistration("Abcdefghij1!"));
    }

    @Test
    void rejectsMissingRequiredCharacterTypes() {
        assertInvalid("abcdefghij1!", "Password must contain at least one uppercase letter.");
        assertInvalid("ABCDEFGHIJ1!", "Password must contain at least one lowercase letter.");
        assertInvalid("Abcdefghijk!", "Password must contain at least one number.");
        assertInvalid("Abcdefghijk1", "Password must contain at least one special character.");
    }

    @Test
    void rejectsWhitespaceAtAnyPosition() {
        String message = "Password must not contain whitespace.";
        assertInvalid(" Abcdefghij1!", message);
        assertInvalid("Abcdefghij1! ", message);
        assertInvalid("Abcdefghij1 !", message);
        assertInvalid("Abcdefghij1!\t", message);
        assertInvalid("Abcdefghij1!" + Character.toString(0x00A0), message);
    }

    @Test
    void enforcesMinimumCharactersAndBcryptByteLimit() {
        assertInvalid(null, "Password must not be blank.");
        assertInvalid(" \t", "Password must not be blank.");
        assertInvalid("Abcdefghi1!", "Password must contain at least 12 characters.");
        assertDoesNotThrow(() -> policy.validateForRegistration("Abcdefghij1!" + "\u00E9".repeat(30)));
        assertInvalid("Abcdefghij1!" + "\u00E9".repeat(31),
                "Password must not exceed 72 UTF-8 bytes.");
    }

    @Test
    void authenticationRemainsCompatibleWithExistingPasswords() {
        assertDoesNotThrow(() -> policy.validateForAuthentication("legacy-password"));
    }

    private void assertInvalid(String password, String message) {
        assertEquals(message, assertThrows(IllegalArgumentException.class,
                () -> policy.validateForRegistration(password)).getMessage());
    }
}
