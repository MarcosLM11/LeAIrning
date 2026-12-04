package dev.marcos.sourceservice.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import java.time.Duration;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.Supplier;

@Component
public class SourceStorage {

    private static final Duration UPLOAD_TTL = Duration.ofMinutes(15);

    private final S3Client client;
    private final S3Presigner presigner;
    private final String bucket;

    public SourceStorage(S3Client client, S3Presigner presigner, @Value("${leairning.storage.bucket}") String bucket) {
        this.client = client;
        this.presigner = presigner;
        this.bucket = bucket;
    }

    public void createBucketIfMissing() {
        run(() -> {
            try {
                client.headBucket(request -> request.bucket(bucket));
            } catch (NoSuchBucketException _) {
                client.createBucket(request -> request.bucket(bucket));
            }
            return null;
        });
    }

    public String uploadUrl(UUID id) {
        return run(() -> presigner.presignPutObject(presign -> presign
                        .signatureDuration(UPLOAD_TTL)
                        .putObjectRequest(request -> request.bucket(bucket).key(uploadKey(id))))
                .url()
                .toString());
    }

    public void writeText(UUID id, String text) {
        run(() -> client.putObject(
                request -> request.bucket(bucket).key(fileKey(id)).contentType("text/plain; charset=utf-8"),
                RequestBody.fromString(text)
        ));
    }

    public OptionalLong promoteUpload(UUID id) {
        return run(() -> {
            try {
                client.copyObject(request -> request
                        .sourceBucket(bucket)
                        .sourceKey(uploadKey(id))
                        .destinationBucket(bucket)
                        .destinationKey(fileKey(id)));
            } catch (S3Exception e) {
                if ("NoSuchKey".equals(e.awsErrorDetails().errorCode())) {
                    return OptionalLong.empty();
                }
                throw e;
            }
            var copy = client.headObject(request -> request.bucket(bucket).key(fileKey(id)));
            return OptionalLong.of(copy.contentLength());
        });
    }

    public void deleteUpload(UUID id) {
        delete(uploadKey(id));
    }

    public void deleteAll(UUID id) {
        delete(uploadKey(id));
        delete(fileKey(id));
        deleteParsed(id);
    }

    private void deleteParsed(UUID id) {
        run(() -> {
            client.listObjectsV2Paginator(request -> request.bucket(bucket).prefix("parsed/" + id + "/"))
                    .contents()
                    .forEach(object -> delete(object.key()));
            return null;
        });
    }

    private void delete(String key) {
        run(() -> client.deleteObject(request -> request.bucket(bucket).key(key)));
    }

    private static String uploadKey(UUID id) {
        return "uploads/" + id;
    }

    private static String fileKey(UUID id) {
        return "sources/" + id;
    }

    private static <T> T run(Supplier<T> call) {
        try {
            return call.get();
        } catch (SdkException e) {
            throw new StorageException(e);
        }
    }
}
