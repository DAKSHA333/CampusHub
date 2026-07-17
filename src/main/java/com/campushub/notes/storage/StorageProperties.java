package com.campushub.notes.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Storage settings for note uploads.
 */
@ConfigurationProperties(prefix = "app.storage")
public class StorageProperties {

    private String provider = "local";
    private String localRoot = "uploads/notes";
    private String localPublicPath = "/uploads/notes";
    private String cloudinaryCloudName = "";
    private String cloudinaryUploadPreset = "";
    private String cloudinaryFolder = "campushub/notes";

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getLocalRoot() {
        return localRoot;
    }

    public void setLocalRoot(String localRoot) {
        this.localRoot = localRoot;
    }

    public String getLocalPublicPath() {
        return localPublicPath;
    }

    public void setLocalPublicPath(String localPublicPath) {
        this.localPublicPath = localPublicPath;
    }

    public String getCloudinaryCloudName() {
        return cloudinaryCloudName;
    }

    public void setCloudinaryCloudName(String cloudinaryCloudName) {
        this.cloudinaryCloudName = cloudinaryCloudName;
    }

    public String getCloudinaryUploadPreset() {
        return cloudinaryUploadPreset;
    }

    public void setCloudinaryUploadPreset(String cloudinaryUploadPreset) {
        this.cloudinaryUploadPreset = cloudinaryUploadPreset;
    }

    public String getCloudinaryFolder() {
        return cloudinaryFolder;
    }

    public void setCloudinaryFolder(String cloudinaryFolder) {
        this.cloudinaryFolder = cloudinaryFolder;
    }
}
