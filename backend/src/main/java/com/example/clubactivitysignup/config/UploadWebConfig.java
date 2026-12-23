package com.example.clubactivitysignup.config;

import com.example.clubactivitysignup.common.StoragePaths;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 把 /uploads/** 映射到本地存储目录（仅图片静态资源）。
 */
@Configuration
public class UploadWebConfig implements WebMvcConfigurer {

    @Value("${app.storage.dir:}")
    private String storageDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = StoragePaths.resolve(storageDir).replace('\\', '/');
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + location);
    }
}
