package dev.marcos.chatservice.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public class ChatDTOs {

    public record ChatRequest(
            @NotNull UUID conversationId,
            @NotBlank String message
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
