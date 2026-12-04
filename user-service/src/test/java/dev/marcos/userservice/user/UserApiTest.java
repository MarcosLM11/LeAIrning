package dev.marcos.userservice.user;

import dev.marcos.userservice.JwtRequests;
import dev.marcos.userservice.security.AuthorizationConfig;
import dev.marcos.userservice.security.ProfileAccess;
import dev.marcos.userservice.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, AuthorizationConfig.class, ProfileAccess.class, JwtRequests.class})
class UserApiTest {

    private static final String URL = "/api/v1/users";
    private static final String BODY = """
            {"pictureUrl":"pic","username":"intruder","email":"intruder@example.com"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtDecoder decoder;

    @MockitoBean
    private UserService service;

    private final UUID id = UUID.randomUUID();

    private User existingUser() {
        return User.builder().id(id).subject("user").username("old").email("old@example.com").build();
    }

    @Test
    void createsUser() throws Exception {
        when(service.createUser(argThat(user -> "user".equals(user.getSubject()))))
                .thenAnswer(call -> call.getArgument(0));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("ana"))
                .andExpect(jsonPath("$.email").value("ana@example.com"))
                .andExpect(jsonPath("$.subject").doesNotExist());
    }

    @Test
    void rejectsTokenWithoutEmail() throws Exception {
        mvc.perform(post(URL).with(jwt()).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest());

        verify(service, never()).createUser(any(User.class));
    }

    @Test
    void listsUsers() throws Exception {
        when(service.getUsers(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(existingUser())));

        mvc.perform(get(URL).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("old"))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void getsUserById() throws Exception {
        when(service.getUser(id)).thenReturn(Optional.of(existingUser()));

        mvc.perform(get(URL + "/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    void returnsNotFoundForMissingUser() throws Exception {
        when(service.getUser(id)).thenReturn(Optional.empty());
        when(service.updateUser(eq(id), any(User.class))).thenReturn(Optional.empty());

        mvc.perform(get(URL + "/{id}", id).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin")))).andExpect(status().isNotFound());
        mvc.perform(put(URL + "/{id}", id).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin"))).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNotFound());
    }

    @Test
    void updatesUser() throws Exception {
        when(service.getUser(id)).thenReturn(Optional.of(existingUser()));
        var updated = User.builder().id(id).username("ana").email("ana@example.com").build();
        when(service.updateUser(eq(id), argThat(changes -> "ana".equals(changes.getUsername()))))
                .thenReturn(Optional.of(updated));

        mvc.perform(put(URL + "/{id}", id).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.username").value("ana"))
                .andExpect(jsonPath("$.email").value("ana@example.com"));
    }

    @Test
    void deletesUser() throws Exception {
        when(service.getUser(id)).thenReturn(Optional.of(existingUser()));
        mvc.perform(delete(URL + "/{id}", id)).andExpect(status().isNoContent());

        verify(service).deleteUser(id);
    }

    @Test
    void rejectsRequestWithoutToken() throws Exception {
        mvc.perform(get(URL).with(anonymous())).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @Test
    void answersErrorsWithProblemDetail() throws Exception {
        when(service.createUser(any(User.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("not json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void rejectsPictureUrlThatDoesNotFit() throws Exception {
        when(service.getUser(id)).thenReturn(Optional.of(existingUser()));
        var body = "{\"pictureUrl\":\"%s\"}".formatted("x".repeat(256));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        mvc.perform(put(URL + "/{id}", id).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());

        verify(service, never()).createUser(any());
        verify(service, never()).updateUser(any(), any());
    }

    @Test
    void forbidsAccessToOtherProfiles() throws Exception {
        var other = User.builder().id(id).subject("someone-else").build();
        when(service.getUser(id)).thenReturn(Optional.of(other));

        mvc.perform(get(URL)).andExpect(status().isForbidden());
        mvc.perform(get(URL + "/{id}", id)).andExpect(status().isForbidden());
        mvc.perform(put(URL + "/{id}", id).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(delete(URL + "/{id}", id)).andExpect(status().isForbidden());

        verify(service, never()).updateUser(any(), any());
        verify(service, never()).deleteUser(any());
    }

    @Test
    void returnsOwnProfile() throws Exception {
        when(service.getUserBySubject("user")).thenReturn(Optional.of(existingUser()));

        mvc.perform(get(URL + "/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
    }
}
