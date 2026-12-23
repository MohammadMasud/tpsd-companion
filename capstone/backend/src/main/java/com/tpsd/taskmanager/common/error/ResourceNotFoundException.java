package com.tpsd.taskmanager.common.error;

/** Mapped to 404. Also used when a resource exists but belongs to another user (FR-6). */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
