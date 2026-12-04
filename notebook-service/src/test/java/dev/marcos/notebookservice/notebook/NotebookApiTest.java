package dev.marcos.notebookservice.notebook;

import dev.marcos.notebookservice.JwtRequests;
import dev.marcos.notebookservice.security.SecurityConfig;
import org.junit.jupiter.api.Test;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotebookController.class)
@Import({SecurityConfig.class, JwtRequests.class})
class NotebookApiTest {

    private static final String URL = "/api/v1/notebooks";
    private static final String BODY = """
            {"title":"Networks","tags":["exam"],"ownerId":"intruder"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtDecoder decoder;

    @MockitoBean
    private NotebookService service;

    private final UUID id = UUID.randomUUID();

    private static RequestPostProcessor scope(String scope) {
        return jwt().authorities(new SimpleGrantedAuthority("SCOPE_" + scope));
    }

    @Test
    void createsNotebookOwnedByTheTokenSubject() throws Exception {
        when(service.createNotebook(argThat(notebook -> "user".equals(notebook.getOwnerId()))))
                .thenAnswer(call -> call.getArgument(0));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Networks"))
                .andExpect(jsonPath("$.tags[0]").value("exam"))
                .andExpect(jsonPath("$.ownerId").doesNotExist());
    }

    @Test
    void listsOwnNotebooks() throws Exception {
        var notebook = Notebook.builder().id(id).title("Networks").build();
        when(service.getNotebooks(eq("user"), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(notebook)));

        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Networks"))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void answersNotFoundForNotebooksTheCallerDoesNotOwn() throws Exception {
        when(service.getNotebook(id, "user")).thenReturn(Optional.empty());
        when(service.updateNotebook(eq(id), eq("user"), any(Notebook.class))).thenReturn(Optional.empty());

        mvc.perform(get(URL + "/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(patch(URL + "/{id}", id).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletesOnlyOnBehalfOfTheCaller() throws Exception {
        mvc.perform(delete(URL + "/{id}", id)).andExpect(status().isNoContent());

        verify(service).deleteNotebook(id, "user");
    }

    @Test
    void rejectsInvalidNotebooks() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"no title"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Networks","tags":[" "]}
                                """))
                .andExpect(status().isBadRequest());
        mvc.perform(patch(URL + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"  "}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void rejectsRequestsWithoutToken() throws Exception {
        mvc.perform(get(URL).with(anonymous())).andExpect(status().isUnauthorized());
        mvc.perform(post(URL).with(anonymous()).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @Test
    void forbidsReadingWithoutTheReadScope() throws Exception {
        mvc.perform(get(URL).with(scope("notebooks:write"))).andExpect(status().isForbidden());
        mvc.perform(get(URL + "/{id}", id).with(scope("chat"))).andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void forbidsWritingWithoutTheWriteScope() throws Exception {
        var readOnly = scope("notebooks:read");

        mvc.perform(post(URL).with(readOnly).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        mvc.perform(patch(URL + "/{id}", id).with(readOnly).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        mvc.perform(delete(URL + "/{id}", id).with(readOnly)).andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }
}
