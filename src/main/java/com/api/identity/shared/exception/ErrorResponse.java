package com.api.identity.shared.exception;

public record ErrorResponse(String statusCode, String title, String detail) {
}
