package br.costa.passwordguard.exception;

public class PasswordTooLongException extends RuntimeException {

    public PasswordTooLongException() {
        super("Password must not exceed 72 bytes in UTF-8.");
    }
}
