package com.api.identity.shared.exception;

public sealed class DomainException extends RuntimeException
        permits BusinessException, EntityAlreadyExistsException, EntityNotFoundException, PermissionDeniedException,
        ServiceException {

    protected DomainException(String message) {
        super(message);
    }

    protected DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
