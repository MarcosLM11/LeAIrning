package dev.marcos.sourceservice;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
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

        mvc.perform(delete(URL, id)).andExpect(status().isNoContent());
        mvc.perform(get(URL, id)).andExpect(status().isNotFound());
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
