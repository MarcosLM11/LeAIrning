package dev.marcos.sourceservice;

import io.minio.BucketExistsArgs;
import io.minio.CopyObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.Http;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import io.minio.SourceObject;
import io.minio.StatObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.errors.MinioException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class SourceStorage {

    private static final int UPLOAD_MINUTES = 15;

    private final MinioClient client;
    private final String bucket;

    public SourceStorage(MinioClient client, @Value("${leairning.storage.bucket}") String bucket) {
        this.client = client;
        this.bucket = bucket;
    }

    public void createBucketIfMissing() {
        run(() -> {
            if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
            return null;
        });
    }

    public String uploadUrl(UUID id) {
        return run(() -> client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .method(Http.Method.PUT)
                .bucket(bucket)
                .object(uploadKey(id))
                .expiry(UPLOAD_MINUTES, TimeUnit.MINUTES)
                .build()));
    }

    public OptionalLong promoteUpload(UUID id) {
        return run(() -> {
            try {
                client.copyObject(CopyObjectArgs.builder()
                        .bucket(bucket)
                        .object(fileKey(id))
                        .source(SourceObject.builder().bucket(bucket).object(uploadKey(id)).build())
                        .build());
            } catch (ErrorResponseException e) {
                if ("NoSuchKey".equals(e.errorResponse().code())) {
                    return OptionalLong.empty();
                }
                throw e;
            }
            var copy = client.statObject(StatObjectArgs.builder().bucket(bucket).object(fileKey(id)).build());
            return OptionalLong.of(copy.size());
        });
    }

    public void deleteUpload(UUID id) {
        delete(uploadKey(id));
    }

    public void deleteAll(UUID id) {
        delete(uploadKey(id));
        delete(fileKey(id));
    }

    private void delete(String key) {
        run(() -> {
            client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(key).build());
            return null;
        });
    }

    private static String uploadKey(UUID id) {
        return "uploads/" + id;
    }

    private static String fileKey(UUID id) {
        return "sources/" + id;
    }

    private static <T> T run(StorageCall<T> call) {
        try {
            return call.run();
        } catch (MinioException e) {
            throw new StorageException(e);
        }
    }

    private interface StorageCall<T> {

        T run() throws MinioException;
    }
}
