package br.costa.passwordguard.exception;

public class VaultCryptographyException extends RuntimeException {

    public VaultCryptographyException(Throwable cause) {
        super("Unable to process vault data.", cause);
    }
}
