package com.tis.tenderintelligence.exception;

public class OcrUnavailableException extends TisException {

    private static final long serialVersionUID = 1L;

    public OcrUnavailableException(String message) {
        super(ErrorCode.OCR_ENGINE_UNAVAILABLE, message);
    }

    public OcrUnavailableException(String message, Throwable cause) {
        super(ErrorCode.OCR_ENGINE_UNAVAILABLE, message, cause);
    }
}
