package com.tis.tenderintelligence.exception;

public class DocumentParsingException extends TisException {

    private static final long serialVersionUID = 1L;

    public DocumentParsingException(String message) {
        super(ErrorCode.DOCUMENT_PARSING_FAILED, message);
    }

    public DocumentParsingException(String message, Throwable cause) {
        super(ErrorCode.DOCUMENT_PARSING_FAILED, message, cause);
    }
}
