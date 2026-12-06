package com.tis.tenderintelligence.exception;

public class CorruptedDocumentException extends TisException {

    private static final long serialVersionUID = 1L;

    public CorruptedDocumentException(String message) {
        super(ErrorCode.CORRUPTED_DOCUMENT, message);
    }

    public CorruptedDocumentException(String message, Throwable cause) {
        super(ErrorCode.CORRUPTED_DOCUMENT, message, cause);
    }
}
