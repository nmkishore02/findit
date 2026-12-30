package com.kishore.findit.exception;

/** Thrown when a logged-in user tries to change something they do not own. Becomes HTTP 403. */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
