package com.campushub.config;

import com.campushub.notes.storage.StorageProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

/**
 * Serves local uploaded note files when local storage is selected.
 */
@Configuration
@EnableConfigurationProperties(StorageProperties.class)
public class StaticResourceConfiguration implements WebMvcConfigurer {

    private final StorageProperties storageProperties;

    public StaticResourceConfiguration(StorageProperties storageProperties) {
        this.storageProperties = storageProperties;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if (!"local".equalsIgnoreCase(storageProperties.getProvider())) {
            return;
        }
        String publicPath = storageProperties.getLocalPublicPath().endsWith("/")
                ? storageProperties.getLocalPublicPath()
                : storageProperties.getLocalPublicPath() + "/";
        Path root = Path.of(storageProperties.getLocalRoot()).toAbsolutePath().normalize();
        registry.addResourceHandler(publicPath + "**")
                .addResourceLocations(root.toUri().toString());
    }
}
