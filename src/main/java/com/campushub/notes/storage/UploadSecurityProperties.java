package com.campushub.notes.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/**
 * Security limits for note uploads.
 */
@ConfigurationProperties(prefix = "app.upload.notes")
public class UploadSecurityProperties {

    private DataSize maxSize = DataSize.ofMegabytes(10);

    public DataSize getMaxSize() {
        return maxSize;
    }

    public void setMaxSize(DataSize maxSize) {
        this.maxSize = maxSize;
    }
}
