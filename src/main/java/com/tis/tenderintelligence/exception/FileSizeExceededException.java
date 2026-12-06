package com.tis.tenderintelligence.exception;

public class FileSizeExceededException extends TisException {

    private static final long serialVersionUID = 1L;

    public FileSizeExceededException(String message) {
        super(ErrorCode.FILE_TOO_LARGE, message);
    }
}
