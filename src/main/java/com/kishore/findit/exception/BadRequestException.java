package com.kishore.findit.exception;

/** Thrown when a request parameter has a value the API does not accept. Becomes HTTP 400. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
