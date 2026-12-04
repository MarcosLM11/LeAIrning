package dev.marcos.sourceservice;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StorageConfig {

    @Bean
    MinioClient minioClient(
            @Value("${leairning.storage.endpoint}") String endpoint,
            @Value("${leairning.storage.access-key}") String accessKey,
            @Value("${leairning.storage.secret-key}") String secretKey
    ) {
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .region("us-east-1")
                .build();
    }

    @Bean
    ApplicationRunner createBucket(SourceStorage storage) {
        return _ -> storage.createBucketIfMissing();
    }
}
