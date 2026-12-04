package dev.marcos.ingestionservice.storage;

import dev.marcos.ingestionservice.fetch.SourceContent;
import dev.marcos.ingestionservice.ingestion.PermanentIngestionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import java.util.UUID;

@Component
public class IngestionStorage {

    private final S3Client client;
    private final String bucket;

    public IngestionStorage(S3Client client, @Value("${leairning.storage.bucket}") String bucket) {
        this.client = client;
        this.bucket = bucket;
    }

    public byte[] readSource(UUID id) {
        try {
            return client.getObjectAsBytes(request -> request.bucket(bucket).key("sources/" + id))
                    .asByteArray();
        } catch (NoSuchKeyException e) {
            throw new PermanentIngestionException("The file does not exist", e);
        } catch (SdkException e) {
            throw new StorageException(e);
        }
    }

    public void writeSource(UUID id, SourceContent content) {
        try {
            client.putObject(
                    request -> request.bucket(bucket).key("sources/" + id).contentType(content.contentType()),
                    RequestBody.fromBytes(content.bytes())
            );
        } catch (SdkException e) {
            throw new StorageException(e);
        }
    }

    public String writeParsed(UUID id, String version, String jsonl) {
        var key = "parsed/" + id + "/v" + version + ".jsonl";
        try {
            client.putObject(
                    request -> request.bucket(bucket).key(key).contentType("application/jsonl"),
                    RequestBody.fromString(jsonl)
            );
        } catch (SdkException e) {
            throw new StorageException(e);
        }
        return key;
    }
}
