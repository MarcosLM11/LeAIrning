package dev.marcos.apigateway.session;

import dev.marcos.apigateway.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest(properties = "leairning.session.encryption-key=test-key-test-key-test-key-test-key")
@Import(TestcontainersConfiguration.class)
class SessionEncryptionTest {

    @Autowired
    private SessionRepository<? extends Session> sessions;

    @Autowired
    private RedisConnectionFactory redis;

    @MockitoBean
    private ClientRegistrationRepository registrations;

    @Test
    void storesSessionsEncryptedAndDiscardsUnreadableOnes() {
        var id = save(sessions);
        var key = ("spring:session:sessions:" + id).getBytes(StandardCharsets.UTF_8);

        assertEquals("secret-token", sessions.findById(id).getAttribute("token"));
        try (var connection = redis.getConnection()) {
            var stored = connection.hashCommands().hGetAll(key);
            assertFalse(stored.isEmpty());
            stored.values().forEach(value ->
                    assertFalse(new String(value, StandardCharsets.ISO_8859_1).contains("secret-token")));

            stored.keySet().forEach(field -> connection.hashCommands().hSet(key, field, new byte[64]));
        }

        assertNull(sessions.findById(id));
    }

    private static <S extends Session> String save(SessionRepository<S> repository) {
        var session = repository.createSession();
        session.setAttribute("token", "secret-token");
        repository.save(session);
        return session.getId();
    }
}
