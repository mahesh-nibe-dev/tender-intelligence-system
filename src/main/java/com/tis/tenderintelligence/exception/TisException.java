package com.tis.tenderintelligence.exception;

public abstract class TisException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorCode errorCode;

    protected TisException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    protected TisException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
