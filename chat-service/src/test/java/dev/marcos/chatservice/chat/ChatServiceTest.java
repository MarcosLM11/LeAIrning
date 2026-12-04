package dev.marcos.chatservice.chat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.InMemorySessionRepository;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private ChatModel model;

    @Captor
    private ArgumentCaptor<Prompt> prompt;

    private ChatService service() {
        when(model.getOptions()).thenReturn(ChatOptions.builder().build());
        var sessions = DefaultSessionService.builder()
                .sessionRepository(InMemorySessionRepository.builder().build())
                .build();
        var advisor = new ChatConfig().sessionMemoryAdvisor(sessions);
        return new ChatService(ChatClient.builder(model).defaultAdvisors(advisor).build());
    }

    @Test
    void remembersOnlyItsOwnConversation() {
        var service = service();
        var id = UUID.randomUUID();
        when(model.call(prompt.capture()))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage("hi")))));

        service.chat("ana", id, "hello");
        service.chat("ana", id, "how are {you}?");

        assertEquals(List.of("hello", "hi", "how are {you}?"), sentTexts());

        service.chat("ana", UUID.randomUUID(), "other");

        assertEquals(List.of("other"), sentTexts());

        service.chat("eva", id, "mine?");

        assertEquals(List.of("mine?"), sentTexts());
    }

    private List<String> sentTexts() {
        return prompt.getValue().getInstructions().stream().map(Message::getText).toList();
    }
}
