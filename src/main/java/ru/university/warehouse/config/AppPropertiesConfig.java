package ru.university.warehouse.config;

import java.nio.file.Path;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import lombok.RequiredArgsConstructor;

@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(StorageProperties.class)
public class AppPropertiesConfig implements WebMvcConfigurer {
    private final StorageProperties storage;
    private final RequestLoggingInterceptor logging;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String directory = Path.of(storage.getRootDir(), "clothes-photos").toAbsolutePath().toUri().toString();
        registry.addResourceHandler("/clothes-photos/**")
                .addResourceLocations(directory.endsWith("/") ? directory : directory + "/");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(logging).addPathPatterns("/api/**");
    }
}
