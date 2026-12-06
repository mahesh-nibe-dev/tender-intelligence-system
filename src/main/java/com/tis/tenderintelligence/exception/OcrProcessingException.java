package com.tis.tenderintelligence.exception;

public class OcrProcessingException extends TisException {

    private static final long serialVersionUID = 1L;

    public OcrProcessingException(String message) {
        super(ErrorCode.OCR_PROCESSING_FAILED, message);
    }

    public OcrProcessingException(String message, Throwable cause) {
        super(ErrorCode.OCR_PROCESSING_FAILED, message, cause);
    }
}
