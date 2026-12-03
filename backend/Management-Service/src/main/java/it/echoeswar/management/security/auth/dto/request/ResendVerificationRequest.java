package it.echoeswar.management.security.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Email address for a public request to resend an account verification link.
 *
 * @param email address to check for a pending account; responses do not reveal whether it exists
 */
public record ResendVerificationRequest(
        @NotBlank @Email String email
) {
}
