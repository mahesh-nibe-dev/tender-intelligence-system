package com.tis.tenderintelligence.exception;

public class UnsupportedFileTypeException extends TisException {

    private static final long serialVersionUID = 1L;

    public UnsupportedFileTypeException(String message) {
        super(ErrorCode.UNSUPPORTED_FILE_TYPE, message);
    }
}
