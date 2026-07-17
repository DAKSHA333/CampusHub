package com.campushub.notes.storage;

import com.campushub.exception.BusinessException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Re-saves PDFs with PDFBox to strip active parser state and mutable document metadata.
 */
@Component
public class PdfSanitizer {

    public byte[] sanitize(byte[] content) {
        try (PDDocument document = Loader.loadPDF(content); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            document.setDocumentInformation(new PDDocumentInformation());
            document.getDocumentCatalog().setMetadata(null);
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new BusinessException("Uploaded PDF could not be sanitized");
        }
    }
}
