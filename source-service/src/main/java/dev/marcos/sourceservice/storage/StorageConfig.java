package dev.marcos.sourceservice.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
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

    @Bean
    S3Presigner s3Presigner(
            @Value("${leairning.storage.endpoint}") URI endpoint,
            @Value("${leairning.storage.access-key}") String accessKey,
            @Value("${leairning.storage.secret-key}") String secretKey
    ) {
        return S3Presigner.builder()
                .endpointOverride(endpoint)
                .credentialsProvider(credentials(accessKey, secretKey))
                .region(Region.US_EAST_1)
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build();
    }

    @Bean
    ApplicationRunner createBucket(SourceStorage storage) {
        return _ -> storage.createBucketIfMissing();
    }

    private static StaticCredentialsProvider credentials(String accessKey, String secretKey) {
        return StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey));
    }
}
