package com.tis.tenderintelligence.exception;

public class InvalidFileException extends TisException {

    private static final long serialVersionUID = 1L;

    public InvalidFileException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public InvalidFileException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }
}
