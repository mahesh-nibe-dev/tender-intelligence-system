package com.tis.tenderintelligence.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    BAD_REQUEST(HttpStatus.BAD_REQUEST),
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST),
    MISSING_FILE(HttpStatus.BAD_REQUEST),
    EMPTY_FILE(HttpStatus.BAD_REQUEST),
    INVALID_FILENAME(HttpStatus.BAD_REQUEST),
    INVALID_FILE_SIGNATURE(HttpStatus.BAD_REQUEST),
    MIME_TYPE_MISMATCH(HttpStatus.BAD_REQUEST),
    INVALID_FILE(HttpStatus.BAD_REQUEST),
    NOT_FOUND(HttpStatus.NOT_FOUND),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED),
    FILE_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    UNSUPPORTED_FILE_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    CORRUPTED_DOCUMENT(HttpStatus.UNPROCESSABLE_ENTITY),
    ENCRYPTED_DOCUMENT(HttpStatus.UNPROCESSABLE_ENTITY),
    DOCUMENT_PARSING_FAILED(HttpStatus.UNPROCESSABLE_ENTITY),
    OCR_ENGINE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE),
    OCR_PROCESSING_FAILED(HttpStatus.INTERNAL_SERVER_ERROR),
    OUTPUT_VALIDATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR),
    JSON_SERIALIZATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus httpStatus;

    ErrorCode(HttpStatus httpStatus) {
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
