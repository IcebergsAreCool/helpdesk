package com.example.helpdesk.kernel;

/**
 * Thrown by a value that refuses to be created, for example a title that is too
 * short. It carries a stable code and a message in the language of the
 * business. Use cases turn it into a {@link Violation} for the field they
 * were checking.
 */
public final class InvalidValue extends IllegalArgumentException {

    private final String code;

    public InvalidValue(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
