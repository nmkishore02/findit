package com.kishore.findit.exception;

/** Thrown when an uploaded file is empty, too large or not an allowed image. Becomes HTTP 400. */
public class InvalidFileException extends RuntimeException {

    public InvalidFileException(String message) {
        super(message);
    }
}
