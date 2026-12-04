package dev.marcos.ingestionservice.ingestion;

import dev.marcos.ingestionservice.PdfFiles;
import dev.marcos.ingestionservice.StorageContainerConfiguration;
import dev.marcos.ingestionservice.TestcontainersConfiguration;
import dev.marcos.ingestionservice.job.JobStatus;
import dev.marcos.ingestionservice.job.IngestionErrorRepository;
import dev.marcos.ingestionservice.job.IngestionJobRepository;
import dev.marcos.ingestionservice.storage.StorageException;
import dev.marcos.ingestionservice.storage.IngestionStorage;
import dev.marcos.ingestionservice.ingestion.EventDTOs.SourceRegistered;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import tools.jackson.databind.json.JsonMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "management.server.port=0")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@Import({TestcontainersConfiguration.class, StorageContainerConfiguration.class})
class IngestionIntegrationTest {

    private static final String BUCKET = "sources";
    private static final UUID NOTEBOOK = UUID.randomUUID();

    @LocalManagementPort
    private int managementPort;

    @Autowired
    private KafkaTemplate<String, String> kafka;

    @Autowired
    private JsonMapper mapper;

    @Autowired
    private IngestionJobRepository jobs;

    @Autowired
    private IngestionErrorRepository errors;

    @Autowired
    private ConsumerFactory<Object, Object> consumers;

    @Autowired
    private S3Client storage;

    @MockitoSpyBean
    private IngestionStorage ingestionStorage;

    @Test
    void doesNotHoldBackOtherFilesWhileOneIsWaitingForARetry() throws Exception {
        var delayed = UUID.randomUUID();
        var next = UUID.randomUUID();
        createBucket();
        upload(delayed, PdfFiles.withPages("Delayed file"));
        upload(next, PdfFiles.withPages("Next file"));
        doThrow(new StorageException(new IllegalStateException("down")))
                .doCallRealMethod()
                .when(ingestionStorage).readSource(delayed);

        try (var consumer = consumers.createConsumer("retries", "retries")) {
            consumer.subscribe(List.of(IngestionPublisher.TOPIC));

            send(new SourceRegistered(delayed, NOTEBOOK, "application/pdf", null));
            send(new SourceRegistered(next, NOTEBOOK, "application/pdf", null));
            var keys = new ArrayList<>();
            await().atMost(Duration.ofSeconds(60)).until(() -> {
                consumer.poll(Duration.ofMillis(500)).forEach(record -> {
                    if (record.key().equals(delayed.toString()) || record.key().equals(next.toString())) {
                        keys.add(record.key());
                    }
                });
                return keys.size() == 2;
            });

            assertEquals(List.of(next.toString(), delayed.toString()), keys);
        }
    }

    @Test
    void parsesRegisteredPdfAndReportsTheOneItCannotProcess() throws Exception {
        var parsed = UUID.randomUUID();
        var failed = UUID.randomUUID();
        var pdf = PdfFiles.withPages("Hello ingestion");
        createBucket();
        upload(parsed, pdf);

        try (var consumer = consumers.createConsumer("test", "test")) {
            consumer.subscribe(List.of(IngestionPublisher.TOPIC));

            send(new SourceRegistered(parsed, NOTEBOOK, "application/pdf", null));
            var success = next(consumer);
            send(new SourceRegistered(parsed, NOTEBOOK, "application/pdf", null));
            var repeated = next(consumer);
            send(new SourceRegistered(failed, NOTEBOOK, "image/png", null));
            var failure = next(consumer);

            assertEquals(parsed.toString(), success.key());
            assertEquals("DocumentParsed", type(success));
            assertEquals(failed.toString(), failure.key());
            assertEquals("IngestionFailed", type(failure));
            assertEquals(success.value(), repeated.value());
        }
        var job = jobs.findAll().getFirst();
        assertEquals(JobStatus.SUCCEEDED, job.getStatus());
        assertEquals(1, job.getAttempts());
        assertTrue(errors.findBySourceId(failed).getFirst().isPermanent());
        try (var consumer = consumers.createConsumer("dead", "dead")) {
            consumer.subscribe(List.of(IngestionListener.DEAD_LETTER_TOPIC));
            var dead = KafkaTestUtils.getSingleRecord(consumer, IngestionListener.DEAD_LETTER_TOPIC, Duration.ofSeconds(30));
            // The original message is kept untouched, so it can be sent again.
            assertEquals(mapper.writeValueAsString(new SourceRegistered(failed, NOTEBOOK, "image/png", null)), dead.value());
        }
        try (var consumer = consumers.createConsumer("progress", "progress")) {
            consumer.subscribe(List.of(IngestionPublisher.PROGRESS_TOPIC));
            var types = new ArrayList<String>();
            await().atMost(Duration.ofSeconds(30)).until(() -> {
                consumer.poll(Duration.ofMillis(500)).forEach(record -> {
                    if (record.key().equals(parsed.toString())) {
                        types.add(type(record));
                    }
                });
                return types.size() == 4;
            });
            assertEquals(List.of("IngestionStarted", "IngestionProgress", "IngestionProgress", "IngestionProgress"), types);
        }
        try (var consumer = consumers.createConsumer("replayed", "replayed")) {
            consumer.subscribe(List.of(IngestionPublisher.TOPIC));
            var failures = new ArrayList<>();
            await().atMost(Duration.ofSeconds(30)).until(() -> collect(consumer, failed, failures) == 1);

            assertEquals("{\"replayed\":1}", replayDeadLetters());

            // It fails again, so its result is announced a second time.
            await().atMost(Duration.ofSeconds(30)).until(() -> collect(consumer, failed, failures) == 2);
        }
        var chunks = storage.getObjectAsBytes(request -> request.bucket(BUCKET).key("parsed/" + parsed + "/v3.jsonl"));
        assertTrue(chunks.asUtf8String().contains("Hello ingestion"));
    }

    private void createBucket() {
        storage.createBucket(request -> request.bucket(BUCKET));
    }

    private void upload(UUID id, byte[] file) {
        storage.putObject(request -> request.bucket(BUCKET).key("sources/" + id), RequestBody.fromBytes(file));
    }

    private void send(SourceRegistered event) {
        kafka.send(IngestionListener.SOURCE_TOPIC, event.sourceId().toString(), mapper.writeValueAsString(event)).join();
    }

    private static ConsumerRecord<Object, Object> next(Consumer<Object, Object> consumer) {
        return KafkaTestUtils.getSingleRecord(consumer, IngestionPublisher.TOPIC, Duration.ofSeconds(60));
    }

    private String type(ConsumerRecord<?, ?> record) {
        return mapper.readTree((String) record.value()).get("type").asString();
    }

    private static int collect(Consumer<Object, Object> consumer, UUID key, List<Object> found) {
        for (var record : consumer.poll(Duration.ofMillis(500))) {
            if (record.key().equals(key.toString())) {
                found.add(record.value());
            }
        }
        return found.size();
    }

    private String replayDeadLetters() throws IOException, InterruptedException {
        try (var client = HttpClient.newHttpClient()) {
            var url = URI.create("http://127.0.0.1:" + managementPort + "/actuator/deadletters");
            var request = HttpRequest.newBuilder(url).POST(HttpRequest.BodyPublishers.noBody()).build();
            return client.send(request, HttpResponse.BodyHandlers.ofString()).body();
        }
    }
}
