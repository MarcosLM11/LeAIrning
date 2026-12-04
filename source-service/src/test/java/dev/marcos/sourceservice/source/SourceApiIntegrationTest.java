package dev.marcos.sourceservice.source;

import dev.marcos.sourceservice.JwtRequests;
import dev.marcos.sourceservice.StorageContainerConfiguration;
import dev.marcos.sourceservice.TestcontainersConfiguration;
import dev.marcos.sourceservice.event.KafkaConfig;
import dev.marcos.sourceservice.notebook.NotebookClient;
import com.jayway.jsonpath.JsonPath;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, StorageContainerConfiguration.class, JwtRequests.class})
class SourceApiIntegrationTest {

    private static final String URL = "/api/v1/sources/{id}";
    private static final String COMPLETE = URL + "/upload-complete";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private SourceRepository repository;

    @Autowired
    private KafkaTemplate<String, String> kafka;

    @Autowired
    private ConsumerFactory<Object, Object> consumers;

    @Autowired
    private S3Client s3;

    @Value("${leairning.storage.bucket}")
    private String bucket;

    @MockitoBean
    private NotebookClient notebooks;

    private final UUID notebookId = UUID.randomUUID();

    private final RequestPostProcessor stranger = jwt().jwt(token -> token
            .subject("stranger")
            .claim("scope", "sources:read sources:write"));

    @Test
    void registersUploadsConfirmsListsAndDeletesFilePrivately() throws Exception {
        when(notebooks.exists(eq(notebookId), any())).thenReturn(true);

        var response = mvc.perform(post("/api/v1/notebooks/{id}/sources", notebookId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"FILE","name":"notes.txt","sizeBytes":5}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_UPLOAD"))
                .andReturn().getResponse().getContentAsString();
        var id = UUID.fromString(JsonPath.read(response, "$.id"));
        String uploadUrl = JsonPath.read(response, "$.uploadUrl");

        mvc.perform(post(COMPLETE, id)).andExpect(status().isConflict());
        upload(uploadUrl, "too long");
        mvc.perform(post(COMPLETE, id)).andExpect(status().isConflict());
        upload(uploadUrl, "hello");

        mvc.perform(get(URL, id).with(stranger)).andExpect(status().isNotFound());
        mvc.perform(post(COMPLETE, id).with(stranger)).andExpect(status().isNotFound());
        mvc.perform(delete(URL, id).with(stranger)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/notebooks/{id}/sources", notebookId).with(stranger))
                .andExpect(jsonPath("$.page.totalElements").value(0));

        mvc.perform(post(COMPLETE, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REGISTERED"));
        assertEquals(SourceStatus.REGISTERED, repository.findById(id).orElseThrow().getStatus());
        mvc.perform(get("/api/v1/notebooks/{id}/sources", notebookId))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        try (var consumer = consumers.createConsumer("test", "test")) {
            consumer.subscribe(List.of(KafkaConfig.SOURCE_TOPIC));
            var event = KafkaTestUtils.getSingleRecord(consumer, KafkaConfig.SOURCE_TOPIC, Duration.ofSeconds(30));
            assertEquals(id.toString(), event.key());
            assertEquals(id.toString(), JsonPath.read((String) event.value(), "$.sourceId"));
            assertEquals(notebookId.toString(), JsonPath.read((String) event.value(), "$.notebookId"));
        }

        var parsedKey = "parsed/" + id + "/v1.jsonl";
        s3.putObject(request -> request.bucket(bucket).key(parsedKey), RequestBody.fromString("{}"));
        var parsed = new ProducerRecord<>(KafkaConfig.INGESTION_TOPIC, id.toString(), """
                {"type":"DocumentParsed","sourceId":"%s","contentKey":"%s","chunkCount":1}
                """.formatted(id, parsedKey));
        kafka.send(parsed).join();
        await().atMost(Duration.ofSeconds(30))
                .until(() -> repository.findById(id).orElseThrow().getStatus() == SourceStatus.INDEXING);
        mvc.perform(post(COMPLETE, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INDEXING"));

        mvc.perform(delete(URL, id)).andExpect(status().isNoContent());
        mvc.perform(get(URL, id)).andExpect(status().isNotFound());
        assertEquals(0, s3.listObjectsV2(request -> request.bucket(bucket).prefix("parsed/" + id)).keyCount());
    }

    @Test
    void announcesTextAndUrlSourcesAsSoonAsTheyAreCreated() throws Exception {
        when(notebooks.exists(eq(notebookId), any())).thenReturn(true);

        var text = create("""
                {"type":"TEXT","name":"note","content":"canción"}
                """);
        var url = create("""
                {"type":"URL","name":"page","url":"https://example.org/page"}
                """);

        var stored = s3.getObjectAsBytes(request -> request.bucket(bucket).key("sources/" + text));
        assertEquals("canción", stored.asUtf8String());
        try (var consumer = consumers.createConsumer("created", "created")) {
            consumer.subscribe(List.of(KafkaConfig.SOURCE_TOPIC));
            var events = new HashMap<Object, String>();
            await().atMost(Duration.ofSeconds(30)).until(() -> {
                consumer.poll(Duration.ofMillis(500))
                        .forEach(record -> events.put(record.key(), (String) record.value()));
                return events.containsKey(text) && events.containsKey(url);
            });
            assertEquals("https://example.org/page", JsonPath.read(events.get(url), "$.url"));
            assertEquals("text/plain", JsonPath.read(events.get(text), "$.contentType"));
        }
    }

    @Test
    void removesTheSourcesOfADeletedNotebook() throws Exception {
        when(notebooks.exists(eq(notebookId), any())).thenReturn(true);
        var id = UUID.fromString(create("""
                {"type":"TEXT","name":"note","content":"bye"}
                """));

        kafka.send(KafkaConfig.NOTEBOOK_TOPIC, notebookId.toString(), """
                {"type":"NotebookDeleted","notebookId":"%s","ownerId":"user"}
                """.formatted(notebookId)).join();

        await().atMost(Duration.ofSeconds(30)).until(() -> !repository.existsById(id));
        assertEquals(0, s3.listObjectsV2(request -> request.bucket(bucket).prefix("sources/" + id)).keyCount());
    }

    private String create(String body) throws Exception {
        var response = mvc.perform(post("/api/v1/notebooks/{id}/sources", notebookId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REGISTERED"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private static void upload(String url, String body) throws IOException, InterruptedException {
        try (var client = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(URI.create(url))
                    .PUT(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            assertEquals(200, client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode());
        }
    }
}
