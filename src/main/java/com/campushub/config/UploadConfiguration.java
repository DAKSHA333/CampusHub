package com.campushub.config;

import com.campushub.notes.storage.StorageProperties;
import com.campushub.notes.storage.UploadSecurityProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({StorageProperties.class, UploadSecurityProperties.class})
public class UploadConfiguration {
}
