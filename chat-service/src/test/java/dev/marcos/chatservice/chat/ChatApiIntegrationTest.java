package dev.marcos.chatservice.chat;

import dev.marcos.chatservice.JwtRequests;
import dev.marcos.chatservice.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.session.SessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, JwtRequests.class})
class ChatApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private SessionService sessions;

    @MockitoBean
    private ChatModel model;

    @Test
    void keepsConversationInPostgres() throws Exception {
        var id = UUID.randomUUID();
        var prompt = ArgumentCaptor.forClass(Prompt.class);
        when(model.getOptions()).thenReturn(ChatOptions.builder().build());
        when(model.call(prompt.capture()))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage("hi")))));

        send(id, "hello");
        send(id, "again");

        assertEquals(List.of("hello", "hi", "again"), texts(prompt.getValue().getInstructions()));
        assertEquals(List.of("hello", "hi", "again", "hi"), texts(sessions.getMessages("user:" + id)));
    }

    private void send(UUID id, String message) throws Exception {
        mvc.perform(post("/api/v1/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"conversationId":"%s","message":"%s"}
                                """.formatted(id, message)))
                .andExpect(status().isOk());
    }

    private static List<String> texts(List<Message> messages) {
        return messages.stream().map(Message::getText).toList();
    }
}
