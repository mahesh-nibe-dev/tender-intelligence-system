package com.tis.tenderintelligence.exception;

public class EncryptedDocumentException extends TisException {

    private static final long serialVersionUID = 1L;

    public EncryptedDocumentException(String message) {
        super(ErrorCode.ENCRYPTED_DOCUMENT, message);
    }

    public EncryptedDocumentException(String message, Throwable cause) {
        super(ErrorCode.ENCRYPTED_DOCUMENT, message, cause);
    }
}
