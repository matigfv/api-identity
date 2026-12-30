package com.api.identity.shared.exception;

public final class BusinessException extends DomainException {
    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
