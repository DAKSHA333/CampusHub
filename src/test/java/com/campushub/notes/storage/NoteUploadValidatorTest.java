package com.campushub.notes.storage;

import com.campushub.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NoteUploadValidatorTest {

    private final UploadSecurityProperties properties = new UploadSecurityProperties();
    private final NoteUploadValidator validator = new NoteUploadValidator(properties, new PdfSanitizer());

    @Test
    void validPngUploadShouldReturnSafeGeneratedNameAndDetectedMetadata() {
        MockMultipartFile file = new MockMultipartFile("file", "diagram.png", "image/png", png());

        ValidatedUpload upload = validator.validate(file);

        assertThat(upload.originalFileName()).isEqualTo("diagram.png");
        assertThat(upload.contentType()).isEqualTo("image/png");
        assertThat(upload.storageFileName()).endsWith(".png");
        assertThat(upload.storageFileName()).doesNotContain("diagram");
        assertThat(upload.sizeBytes()).isEqualTo(upload.content().length);
    }

    @Test
    void renamedExecutableShouldBeRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "lecture.pdf", "application/pdf", new byte[]{'M', 'Z', 0, 0});

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Executable uploads are not allowed");
    }

    @Test
    void zipUploadShouldBeRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "notes.zip", "application/zip", new byte[]{'P', 'K', 3, 4, 0});

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Archive uploads are not allowed");
    }

    @Test
    void oversizedUploadShouldBeRejected() {
        properties.setMaxSize(DataSize.ofBytes(4));
        MockMultipartFile file = new MockMultipartFile("file", "diagram.png", "image/png", png());

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Upload exceeds maximum size");
    }

    @Test
    void badDeclaredMimeShouldBeRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "diagram.png", "application/pdf", png());

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Upload MIME type does not match file content");
    }

    @Test
    void extensionMismatchShouldBeRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "diagram.pdf", "image/png", png());

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Upload extension does not match file content");
    }

    @Test
    void pathTraversalFilenameShouldBeRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "..\\secret.png", "image/png", png());

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid upload filename");
    }

    private byte[] png() {
        return new byte[]{
                (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n',
                0, 0, 0, 0, 'I', 'E', 'N', 'D'
        };
    }
}
