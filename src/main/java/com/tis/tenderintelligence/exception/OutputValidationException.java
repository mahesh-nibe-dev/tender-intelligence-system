package com.tis.tenderintelligence.exception;

/**
 * Exception thrown when structured tender output fails Jakarta Bean Validation,
 * cross-result consistency checks, or Jackson JSON serialization.
 */
public class OutputValidationException extends TisException {

    private static final long serialVersionUID = 1L;

    public OutputValidationException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public OutputValidationException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }
}
