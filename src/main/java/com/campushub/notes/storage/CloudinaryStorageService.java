package com.campushub.notes.storage;

import com.campushub.exception.BusinessException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.Base64;
import java.util.Map;

/**
 * Cloudinary-backed storage using an unsigned upload preset configured outside source control.
 */
@Service
@ConditionalOnProperty(prefix = "app.storage", name = "provider", havingValue = "cloudinary")
public class CloudinaryStorageService implements FileStorageService {

    private final StorageProperties properties;
    private final RestClient restClient = RestClient.create();

    public CloudinaryStorageService(StorageProperties properties) {
        this.properties = properties;
    }

    @Override
    public StoredFile store(ValidatedUpload upload) {
        if (!StringUtils.hasText(properties.getCloudinaryCloudName()) || !StringUtils.hasText(properties.getCloudinaryUploadPreset())) {
            throw new BusinessException("Cloudinary storage is not configured");
        }

        String dataUri = "data:" + upload.contentType() + ";base64," + Base64.getEncoder().encodeToString(upload.content());
        LinkedMultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("file", dataUri);
        body.add("upload_preset", properties.getCloudinaryUploadPreset());
        body.add("folder", properties.getCloudinaryFolder());
        body.add("public_id", upload.storageFileName().replaceFirst("\\.[^.]+$", ""));
        body.add("resource_type", "auto");

        Map<String, Object> response = restClient.post()
                .uri("https://api.cloudinary.com/v1_1/{cloudName}/auto/upload", properties.getCloudinaryCloudName())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });

        if (response == null || response.get("secure_url") == null || response.get("public_id") == null) {
            throw new BusinessException("Cloudinary upload failed");
        }
        return new StoredFile(response.get("secure_url").toString(), response.get("public_id").toString());
    }
}
