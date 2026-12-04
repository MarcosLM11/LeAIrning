package dev.marcos.ingestionservice;

import dev.marcos.ingestionservice.EventDTOs.SourceRegistered;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Import({TestcontainersConfiguration.class, StorageContainerConfiguration.class})
class IngestionIntegrationTest {

    private static final String BUCKET = "sources";

    @Autowired
    private KafkaTemplate<String, Object> kafka;

    @Autowired
    private ConsumerFactory<Object, Object> consumers;

    @Autowired
    private S3Client storage;

    @Test
    void parsesRegisteredPdfAndReportsTheOneItCannotProcess() throws Exception {
        var parsed = UUID.randomUUID();
        var failed = UUID.randomUUID();
        var pdf = PdfFiles.withPages("Hello ingestion");
        storage.createBucket(request -> request.bucket(BUCKET));
        storage.putObject(request -> request.bucket(BUCKET).key("sources/" + parsed), RequestBody.fromBytes(pdf));

        try (var consumer = consumers.createConsumer("test", "test")) {
            consumer.subscribe(List.of(IngestionPublisher.TOPIC));

            send(new SourceRegistered(parsed, "application/pdf"));
            var success = next(consumer);
            send(new SourceRegistered(failed, "text/plain"));
            var failure = next(consumer);

            assertEquals(parsed.toString(), success.key());
            assertEquals("DocumentParsed", type(success));
            assertEquals(failed.toString(), failure.key());
            assertEquals("IngestionFailed", type(failure));
        }
        var chunks = storage.getObjectAsBytes(request -> request.bucket(BUCKET).key("parsed/" + parsed + "/v1.jsonl"));
        assertTrue(chunks.asUtf8String().contains("Hello ingestion"));
    }

    private void send(SourceRegistered event) {
        kafka.send(IngestionListener.SOURCE_TOPIC, event.sourceId().toString(), event).join();
    }

    private static ConsumerRecord<Object, Object> next(Consumer<Object, Object> consumer) {
        return KafkaTestUtils.getSingleRecord(consumer, IngestionPublisher.TOPIC, Duration.ofSeconds(60));
    }

    private static String type(ConsumerRecord<?, ?> record) {
        return new String(record.headers().lastHeader("ce_type").value(), StandardCharsets.UTF_8);
    }
}
