package com.campushub.notes.storage;

import com.campushub.exception.BusinessException;
import org.apache.tika.Tika;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Validates uploaded note files by content instead of trusting client-supplied metadata.
 */
@Component
public class NoteUploadValidator {

    private static final Set<String> ALLOWED_TYPES = Set.of("application/pdf", "image/png", "image/jpeg");
    private static final Map<String, Set<String>> EXTENSIONS_BY_TYPE = Map.of(
            "application/pdf", Set.of("pdf"),
            "image/png", Set.of("png"),
            "image/jpeg", Set.of("jpg", "jpeg")
    );
    private final Tika tika = new Tika();
    private final UploadSecurityProperties properties;
    private final PdfSanitizer pdfSanitizer;

    public NoteUploadValidator(UploadSecurityProperties properties, PdfSanitizer pdfSanitizer) {
        this.properties = properties;
        this.pdfSanitizer = pdfSanitizer;
    }

    public ValidatedUpload validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Upload file is required");
        }
        long maxBytes = properties.getMaxSize().toBytes();
        if (file.getSize() > maxBytes) {
            throw new BusinessException("Upload exceeds maximum size");
        }

        String originalFileName = safeOriginalFileName(file.getOriginalFilename());
        String extension = extension(originalFileName);
        byte[] content = content(file);
        rejectBlockedSignature(content);

        String detectedType = tika.detect(content, originalFileName);
        if (!ALLOWED_TYPES.contains(detectedType)) {
            throw new BusinessException("Unsupported upload file type");
        }
        if (!EXTENSIONS_BY_TYPE.get(detectedType).contains(extension)) {
            throw new BusinessException("Upload extension does not match file content");
        }
        String declaredType = normalize(file.getContentType());
        if (declaredType != null && !declaredType.equals(detectedType)) {
            throw new BusinessException("Upload MIME type does not match file content");
        }

        byte[] safeContent = "application/pdf".equals(detectedType) ? pdfSanitizer.sanitize(content) : content;
        String storageFileName = UUID.randomUUID() + "." + preferredExtension(detectedType);
        return new ValidatedUpload(safeContent, storageFileName, originalFileName, detectedType, safeContent.length);
    }

    private byte[] content(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException exception) {
            throw new BusinessException("Unable to read uploaded file");
        }
    }

    private String safeOriginalFileName(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isBlank() || trimmed.contains("..") || trimmed.contains("/") || trimmed.contains("\\")) {
            throw new BusinessException("Invalid upload filename");
        }
        String filename = StringUtils.getFilename(trimmed);
        if (filename == null || filename.isBlank()) {
            throw new BusinessException("Invalid upload filename");
        }
        return filename;
    }

    private String extension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            throw new BusinessException("Upload filename extension is required");
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String normalize(String value) {
        String trimmed = value == null ? null : value.trim().toLowerCase(Locale.ROOT);
        return trimmed == null || trimmed.isBlank() ? null : trimmed;
    }

    private String preferredExtension(String contentType) {
        return switch (contentType) {
            case "application/pdf" -> "pdf";
            case "image/png" -> "png";
            case "image/jpeg" -> "jpg";
            default -> throw new BusinessException("Unsupported upload file type");
        };
    }

    private void rejectBlockedSignature(byte[] content) {
        if (content.length >= 2 && content[0] == 'M' && content[1] == 'Z') {
            throw new BusinessException("Executable uploads are not allowed");
        }
        if (content.length >= 4 && content[0] == 'P' && content[1] == 'K' && content[2] == 3 && content[3] == 4) {
            throw new BusinessException("Archive uploads are not allowed");
        }
        if (startsWith(content, "Rar!") || startsWith(content, "7z")) {
            throw new BusinessException("Archive uploads are not allowed");
        }
    }

    private boolean startsWith(byte[] content, String signature) {
        byte[] bytes = signature.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        if (content.length < bytes.length) {
            return false;
        }
        for (int i = 0; i < bytes.length; i++) {
            if (content[i] != bytes[i]) {
                return false;
            }
        }
        return true;
    }
}
