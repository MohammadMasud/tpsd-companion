package com.tpsd.taskmanager.common.error;

/** Mapped to 409, for example when a username is already taken (US-1). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
