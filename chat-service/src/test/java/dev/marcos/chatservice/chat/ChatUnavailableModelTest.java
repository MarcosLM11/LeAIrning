package dev.marcos.chatservice.chat;

import dev.marcos.chatservice.JwtRequests;
import dev.marcos.chatservice.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import java.io.IOException;
import java.net.ServerSocket;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.http.clients.read-timeout=1s")
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, JwtRequests.class})
class ChatUnavailableModelTest {

    // Accepts connections and never answers.
    private static final ServerSocket SILENT_MODEL = open();

    @Autowired
    private MockMvc mvc;

    @DynamicPropertySource
    static void model(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.ollama.base-url", () -> "http://localhost:" + SILENT_MODEL.getLocalPort());
    }

    @AfterAll
    static void close() throws IOException {
        SILENT_MODEL.close();
    }

    @Test
    @Timeout(20)
    void givesUpOnAModelThatDoesNotAnswer() throws Exception {
        mvc.perform(post("/api/v1/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"conversationId":"%s","message":"hello"}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isBadGateway());
    }

    private static ServerSocket open() {
        try {
            return new ServerSocket(0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
