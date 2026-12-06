package com.tis.tenderintelligence.service;

import com.tis.tenderintelligence.dto.DocumentUploadResponse;
import com.tis.tenderintelligence.dto.DocumentUploadResponse.DocumentMetadata;
import com.tis.tenderintelligence.exception.ErrorCode;
import com.tis.tenderintelligence.exception.InvalidFileException;
import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.validation.FileValidationService;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentUploadServiceTest {

    @Mock
    private FileValidationService fileValidationService;

    @InjectMocks
    private DocumentUploadService documentUploadService;

    @Test
    void uploadAndValidateReturnsSuccessResponseWithValidatedMetadata() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "tender.pdf", "application/pdf", "%PDF-1.7".getBytes(StandardCharsets.US_ASCII));
        DocumentMetadata expectedMetadata = new DocumentMetadata("tender.pdf", DocumentFormat.PDF, 8L);
        when(fileValidationService.validate(file)).thenReturn(expectedMetadata);

        DocumentUploadResponse response = documentUploadService.uploadAndValidate(file);

        assertThat(response.status()).isEqualTo("SUCCESS");
        assertThat(response.message()).isEqualTo("Document uploaded and validated successfully");
        assertThat(response.document()).isEqualTo(expectedMetadata);
        verify(fileValidationService).validate(file);
    }

    @Test
    void uploadAndValidatePropagatesValidationFailure() {
        MockMultipartFile empty = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);
        when(fileValidationService.validate(empty))
                .thenThrow(new InvalidFileException(ErrorCode.EMPTY_FILE, "Uploaded file must not be empty"));

        assertThatThrownBy(() -> documentUploadService.uploadAndValidate(empty))
                .isInstanceOf(InvalidFileException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EMPTY_FILE);
    }
}
