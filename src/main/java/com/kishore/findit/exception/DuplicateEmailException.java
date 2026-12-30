package com.kishore.findit.exception;

/** Thrown when someone registers with an email that already has an account. Becomes HTTP 409. */
public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException(String message) {
        super(message);
    }
}
