package dev.marcos.chatservice.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public class ChatDTOs {

    public record ChatRequest(
            @NotNull UUID conversationId,
            @NotBlank @Size(max = 10_000) String message
    ) {}

    public record ChatResponse(
            UUID conversationId,
            String answer
    ) {
        public static ChatResponse toResponse(UUID conversationId, String answer) {
            return new ChatResponse(conversationId, answer);
        }
    }
}
