package org.compedia.security.authentication.exceptions;

/** Login or token failure. Reported as 401 with a message that doesn't reveal which part was wrong. */
public class AuthenticationFailedException extends RuntimeException {
    public AuthenticationFailedException(String message) {
        super(message);
    }
}
