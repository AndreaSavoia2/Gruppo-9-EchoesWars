package it.echoeswar.management.user.exception;

public class InvalidLinkException extends RuntimeException {
    public InvalidLinkException() {
        super("Verification link is invalid or expired.");
    }
}
