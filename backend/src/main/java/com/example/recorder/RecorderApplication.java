package com.example.recorder;

import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class RecorderApplication {
    public static void main(String[] args) {
        SpringApplication.run(RecorderApplication.class, args);
    }

    /** Only created in gcs mode, so local testing needs no Google credentials. */
    @Bean
    @ConditionalOnProperty(name = "app.storage", havingValue = "gcs")
    Storage storage() {
        return StorageOptions.getDefaultInstance().getService();
    }
}
