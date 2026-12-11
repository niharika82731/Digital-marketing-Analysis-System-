package com.dma.exception;

import org.springframework.http.HttpStatus;

/** Throw this from services to return a clean error message with a chosen HTTP status. */
public class ApiException extends RuntimeException {
    private final HttpStatus status;
    public ApiException(HttpStatus status, String message) { super(message); this.status = status; }
    public HttpStatus getStatus() { return status; }
}
