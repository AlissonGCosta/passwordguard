package br.costa.passwordguard.exception;

public class UserHasPasswordsException extends RuntimeException {

    public UserHasPasswordsException() {
        super("User cannot be deleted while passwords are linked to the account.");
    }
}
