package dev.marcos.sourceservice.source;

import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import java.net.URI;
import java.util.Optional;

@Service
class StorageService {

    private final S3Client client;
    private final S3Presigner presigner;
    private final StorageProperties props;

    StorageService(StorageProperties props) {
        this.props = props;
        var credentials = StaticCredentialsProvider.create(AwsBasicCredentials.create(props.accessKey(), props.secretKey()));
        var pathStyle = S3Configuration.builder().pathStyleAccessEnabled(true).build();

        this.client = S3Client.builder()
                .endpointOverride(URI.create(props.endpoint()))
                .region(Region.US_EAST_1)
                .credentialsProvider(credentials)
                .serviceConfiguration(pathStyle)
                .build();

        // Firmar es un cálculo local: el host público solo entra en la firma, no hay llamada de red.
        this.presigner = S3Presigner.builder()
                .endpointOverride(URI.create(props.publicEndpoint()))
                .region(Region.US_EAST_1)
                .credentialsProvider(credentials)
                .serviceConfiguration(pathStyle)
                .build();

        try {
            client.headBucket(r -> r.bucket(props.bucket()));
        } catch (NoSuchBucketException e) {
            client.createBucket(r -> r.bucket(props.bucket()));
        }
    }

    String presignUpload(String objectKey) {
        return presigner.presignPutObject(r -> r
                        .signatureDuration(props.urlTtl())
                        .putObjectRequest(p -> p.bucket(props.bucket()).key(objectKey)))
                .url()
                .toString();
    }

    Optional<Long> sizeOf(String objectKey) {
        try {
            return Optional.of(client.headObject(r -> r.bucket(props.bucket()).key(objectKey)).contentLength());
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        }
    }

}
