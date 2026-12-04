package dev.marcos.notebookservice.notebook;

import dev.marcos.notebookservice.JwtRequests;
import dev.marcos.notebookservice.TestcontainersConfiguration;
import dev.marcos.notebookservice.event.KafkaConfig;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.kafka.consumer.auto-offset-reset=earliest")
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, JwtRequests.class})
class NotebookApiIntegrationTest {

    private static final String URL = "/api/v1/notebooks";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private NotebookRepository repository;

    @Autowired
    private ConsumerFactory<Object, Object> consumers;

    private final RequestPostProcessor stranger = jwt().jwt(token -> token
            .subject("stranger")
            .claim("scope", "notebooks:read notebooks:write"));

    @Test
    void createsReadsUpdatesListsAndDeletesNotebookPrivately() throws Exception {
        var response = mvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Networks","description":"Exam","tags":["a","b"]}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        var id = UUID.fromString(JsonPath.read(response, "$.id"));
        var created = repository.findById(id).orElseThrow();

        mvc.perform(get(URL + "/{id}", id).with(stranger)).andExpect(status().isNotFound());
        mvc.perform(get(URL).with(stranger)).andExpect(jsonPath("$.page.totalElements").value(0));
        mvc.perform(patch(URL + "/{id}", id).with(stranger)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Stolen"}
                                """))
                .andExpect(status().isNotFound());
        mvc.perform(delete(URL + "/{id}", id).with(stranger)).andExpect(status().isNoContent());

        mvc.perform(patch(URL + "/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Routing","tags":["c"]}
                                """))
                .andExpect(status().isOk());

        var updated = repository.findById(id).orElseThrow();
        assertEquals("Routing", updated.getTitle());
        assertEquals("Exam", updated.getDescription());
        assertEquals(Set.of("c"), updated.getTags());
        assertEquals("user", updated.getOwnerId());
        assertEquals(created.getCreatedAt(), updated.getCreatedAt());
        assertTrue(updated.getUpdatedAt().isAfter(created.getUpdatedAt()));

        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].tags[0]").value("c"));
        mvc.perform(get(URL).param("sort", "nope")).andExpect(status().isBadRequest());

        mvc.perform(delete(URL + "/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get(URL + "/{id}", id)).andExpect(status().isNotFound());

        try (var consumer = consumers.createConsumer("test", "test")) {
            consumer.subscribe(List.of(KafkaConfig.NOTEBOOK_TOPIC));
            var event = KafkaTestUtils.getSingleRecord(consumer, KafkaConfig.NOTEBOOK_TOPIC, Duration.ofSeconds(30));
            assertEquals(id.toString(), event.key());
            assertEquals("NotebookDeleted", JsonPath.read((String) event.value(), "$.type"));
            assertEquals("user", JsonPath.read((String) event.value(), "$.ownerId"));
        }
    }
}
