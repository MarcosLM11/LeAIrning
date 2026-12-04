package dev.marcos.ingestionservice;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import java.net.URI;

@Configuration
public class StorageConfig {

    @Bean
    S3Client s3Client(
            @Value("${leairning.storage.endpoint}") URI endpoint,
            @Value("${leairning.storage.access-key}") String accessKey,
            @Value("${leairning.storage.secret-key}") String secretKey
    ) {
        return S3Client.builder()
                .endpointOverride(endpoint)
                .credentialsProvider(credentials(accessKey, secretKey))
                .region(Region.US_EAST_1)
                // MinIO is addressed as host/bucket, not bucket.host.
                .forcePathStyle(true)
                .build();
    }

    private static StaticCredentialsProvider credentials(String accessKey, String secretKey) {
        return StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey));
    }
}
