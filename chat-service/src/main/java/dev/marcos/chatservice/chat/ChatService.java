package dev.marcos.chatservice.chat;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.advisor.SessionMemoryAdvisor;
import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatClient chatClient;

    public String chat(String subject, UUID conversationId, String message) {
        var sessionId = subject + ":" + conversationId;
        return chatClient.prompt()
                .advisors(advisor ->
                        advisor.param(SessionMemoryAdvisor.SESSION_ID_CONTEXT_KEY, sessionId)
                )
                .user(message)
                .call()
                .content();
    }
}
