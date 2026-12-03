package it.echoeswar.management.security.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Address supplied to the public password reset request endpoint.
 *
 * @param email account email address; responses do not disclose whether it is registered
 */
public record PasswordResetEmailRequest(
        @Schema(description = "Email address associated with the account", example = "player@example.com")
        @NotBlank @Email String email
) {
}
