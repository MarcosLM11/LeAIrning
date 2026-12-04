package dev.marcos.sourceservice.source;

import dev.marcos.sourceservice.JwtRequests;
import dev.marcos.sourceservice.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.client.ResourceAccessException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SourceController.class)
@Import({SecurityConfig.class, JwtRequests.class})
class SourceApiTest {

    private static final String NOTEBOOK_URL = "/api/v1/notebooks/{id}/sources";
    private static final String URL = "/api/v1/sources/{id}";
    private static final String BODY = """
            {"type":"TEXT","name":"Notes","content":"hello","ownerId":"intruder"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtDecoder decoder;

    @MockitoBean
    private SourceService service;

    private final UUID id = UUID.randomUUID();

    private static RequestPostProcessor scope(String scope) {
        return jwt().authorities(new SimpleGrantedAuthority("SCOPE_" + scope));
    }

    @ParameterizedTest
    @ValueSource(strings = {"file:///etc/passwd", "ftp://example.org/a", "https://user:secret@example.org", "nonsense"})
    void rejectsAddressesThatAreNotPublicWebPages(String address) throws Exception {
        mvc.perform(post("/api/v1/notebooks/{id}/sources", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"URL","name":"page","url":"%s"}
                                """.formatted(address)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createsSourceOwnedByTheTokenSubject() throws Exception {
        when(service.createSource(argThat(source -> source != null && "user".equals(source.getOwnerId())), any()))
                .thenAnswer(call -> Optional.of(call.getArgument(0)));

        mvc.perform(post(NOTEBOOK_URL, id).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REGISTERED"))
                .andExpect(jsonPath("$.sizeBytes").value(5))
                .andExpect(jsonPath("$.ownerId").doesNotExist())
                .andExpect(jsonPath("$.uploadUrl").doesNotExist());
    }

    @Test
    void listsSourcesWithoutTheirContent() throws Exception {
        var source = Source.builder().name("Notes").content("hello").build();
        when(service.getSources(eq(id), eq("user"), any(), any(Pageable.class)))
                .thenReturn(Optional.of(new PageImpl<>(List.of(source))));

        mvc.perform(get(NOTEBOOK_URL, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Notes"))
                .andExpect(jsonPath("$.content[0].content").doesNotExist());
    }

    @Test
    void answersNotFoundForWhatTheCallerDoesNotOwn() throws Exception {
        when(service.getSources(eq(id), eq("user"), any(), any(Pageable.class))).thenReturn(Optional.empty());
        when(service.createSource(any(), any())).thenReturn(Optional.empty());
        when(service.getSource(id, "user")).thenReturn(Optional.empty());
        when(service.completeUpload(id, "user")).thenReturn(Optional.empty());

        mvc.perform(get(NOTEBOOK_URL, id)).andExpect(status().isNotFound());
        mvc.perform(post(NOTEBOOK_URL, id).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNotFound());
        mvc.perform(get(URL, id)).andExpect(status().isNotFound());
        mvc.perform(post(URL + "/upload-complete", id)).andExpect(status().isNotFound());
    }

    @Test
    void deletesOnlyOnBehalfOfTheCaller() throws Exception {
        mvc.perform(delete(URL, id)).andExpect(status().isNoContent());

        verify(service).deleteSource(id, "user");
    }

    @Test
    void reportsRejectedUploadsAndUnavailableDependencies() throws Exception {
        when(service.completeUpload(id, "user")).thenThrow(new UploadRejectedException("missing"));
        when(service.getSources(eq(id), eq("user"), any(), any(Pageable.class)))
                .thenThrow(new ResourceAccessException("down"));

        mvc.perform(post(URL + "/upload-complete", id)).andExpect(status().isConflict());
        mvc.perform(get(NOTEBOOK_URL, id)).andExpect(status().isBadGateway());
    }

    @Test
    void rejectsInvalidSources() throws Exception {
        for (var body : List.of(
                """
                {"name":"no type"}
                """,
                """
                {"type":"FILE","name":"no size"}
                """,
                """
                {"type":"FILE","name":"huge","sizeBytes":104857601}
                """,
                """
                {"type":"TEXT","name":"blank","content":" "}
                """)) {
            mvc.perform(post(NOTEBOOK_URL, id).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }

        verifyNoInteractions(service);
    }

    @Test
    void rejectsRequestsWithoutTokenOrScope() throws Exception {
        mvc.perform(get(URL, id).with(anonymous())).andExpect(status().isUnauthorized());
        mvc.perform(get(URL, id).with(scope("sources:write"))).andExpect(status().isForbidden());
        mvc.perform(post(NOTEBOOK_URL, id).with(scope("sources:read"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        mvc.perform(delete(URL, id).with(scope("sources:read"))).andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }
}
