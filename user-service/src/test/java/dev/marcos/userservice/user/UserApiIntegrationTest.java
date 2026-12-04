package dev.marcos.userservice.user;

import dev.marcos.userservice.JwtRequests;
import dev.marcos.userservice.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, JwtRequests.class})
class UserApiIntegrationTest {

    private static final String URL = "/api/v1/users";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository repository;

    @Test
    void createsReadsUpdatesListsAndDeletesUser() throws Exception {
        var response = mvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pictureUrl":"first"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        var id = UUID.fromString(JsonPath.read(response, "$.id"));

        var created = repository.findById(id).orElseThrow();
        assertNotNull(created.getCreatedAt());
        assertNotNull(created.getUpdatedAt());

        mvc.perform(get(URL + "/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ana"));

        mvc.perform(put(URL + "/{id}", id)
                        .with(jwt().jwt(token -> token
                                .claim("preferred_username", "eva")
                                .claim("email", "eva@example.com")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pictureUrl":"second"}
                                """))
                .andExpect(status().isOk());

        var updated = repository.findById(id).orElseThrow();
        assertEquals("eva", updated.getUsername());
        assertEquals("eva@example.com", updated.getEmail());
        assertEquals("user", updated.getSubject());
        assertEquals(created.getCreatedAt(), updated.getCreatedAt());
        assertTrue(updated.getUpdatedAt().isAfter(created.getUpdatedAt()));

        mvc.perform(get(URL).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].username").value("eva"));

        mvc.perform(delete(URL + "/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get(URL + "/{id}", id).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin")))).andExpect(status().isNotFound());
    }
}