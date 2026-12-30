package com.api.identity.shared.exception;

public final class ServiceException extends DomainException {
    public ServiceException(String message) {
        super(message);
    }

    public ServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
