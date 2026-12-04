package dev.marcos.chatservice.chat;

import dev.marcos.chatservice.chat.ChatDTOs.ChatRequest;
import dev.marcos.chatservice.chat.ChatDTOs.ChatResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService service;

    @PostMapping
    public ResponseEntity<ChatResponse> chat(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChatRequest request) {
        var answer = service.chat(jwt.getSubject(), request.conversationId(), request.message());
        return ResponseEntity.ok(ChatResponse.toResponse(request.conversationId(), answer));
    }
}
