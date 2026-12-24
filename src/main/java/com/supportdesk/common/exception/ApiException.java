package com.supportdesk.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base class for all errors we raise on purpose. Each subclass fixes an HTTP status,
 * so services just throw the right exception and the handler does the rest.
 * An optional "field" lets the frontend show the message next to the right input.
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String field;

    protected ApiException(HttpStatus status, String message) {
        this(status, message, null);
    }

    protected ApiException(HttpStatus status, String message, String field) {
        super(message);
        this.status = status;
        this.field = field;
    }

    public HttpStatus getStatus() {
        return status;
    }

    /** The request field this error is about, or null when it is not field-specific. */
    public String getField() {
        return field;
    }
}
