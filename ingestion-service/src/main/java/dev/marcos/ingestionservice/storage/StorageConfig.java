package dev.marcos.ingestionservice.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import java.net.URI;
import java.time.Duration;

@Configuration
public class StorageConfig {

    @Bean
    S3Client s3Client(
            @Value("${leairning.storage.endpoint}") URI endpoint,
            @Value("${leairning.storage.access-key}") String accessKey,
            @Value("${leairning.storage.secret-key}") String secretKey,
            @Value("${leairning.storage.attempt-timeout}") Duration attemptTimeout,
            @Value("${leairning.storage.call-timeout}") Duration callTimeout
    ) {
        return S3Client.builder()
                .endpointOverride(endpoint)
                .credentialsProvider(credentials(accessKey, secretKey))
                .region(Region.US_EAST_1)
                .forcePathStyle(true)
                .overrideConfiguration(configuration -> configuration
                        .apiCallAttemptTimeout(attemptTimeout)
                        .apiCallTimeout(callTimeout))
                .build();
    }

    private static StaticCredentialsProvider credentials(String accessKey, String secretKey) {
        return StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey));
    }
}
