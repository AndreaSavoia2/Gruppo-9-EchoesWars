package it.echoeswar.management.security.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Single-use link token and replacement password submitted by the frontend reset form.
 *
 * @param token raw token received in the email link
 * @param newPassword replacement password, validated against the registration policy
 */
public record ConfirmPasswordResetRequest(
        @Schema(description = "Token from the password reset link", accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank String token,
        @Schema(description = "Replacement account password", format = "password",
                accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank String newPassword
) {
    @Override
    public String toString() {
        return "ConfirmPasswordResetRequest[token=[REDACTED], newPassword=[REDACTED]]";
    }
}
