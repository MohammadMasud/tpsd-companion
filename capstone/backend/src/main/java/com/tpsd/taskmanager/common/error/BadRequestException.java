package com.tpsd.taskmanager.common.error;

/** Mapped to 400 for invalid input that Bean Validation cannot express, such as a bad {@code sort} value. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
