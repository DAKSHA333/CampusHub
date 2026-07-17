package com.campushub.notes.storage;

import com.campushub.exception.BusinessException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Local filesystem storage for development, tests, and self-hosted deployments.
 */
@Service
@ConditionalOnProperty(prefix = "app.storage", name = "provider", havingValue = "local", matchIfMissing = true)
public class LocalStorageService implements FileStorageService {

    private final Path root;
    private final String publicPath;

    public LocalStorageService(StorageProperties properties) {
        this.root = Path.of(properties.getLocalRoot()).toAbsolutePath().normalize();
        this.publicPath = properties.getLocalPublicPath().endsWith("/")
                ? properties.getLocalPublicPath().substring(0, properties.getLocalPublicPath().length() - 1)
                : properties.getLocalPublicPath();
    }

    @Override
    public StoredFile store(ValidatedUpload upload) {
        try {
            Files.createDirectories(root);
            String filename = StringUtils.cleanPath(upload.storageFileName());
            Path target = root.resolve(filename).normalize();
            if (!target.startsWith(root)) {
                throw new BusinessException("Invalid storage path");
            }
            Files.write(target, upload.content());
            return new StoredFile(publicPath + "/" + filename, filename);
        } catch (IOException exception) {
            throw new BusinessException("Unable to store uploaded file");
        }
    }
}
