package dev.marcos.chatservice;

import dev.marcos.chatservice.ChatDTOs.ChatRequest;
import dev.marcos.chatservice.ChatDTOs.ChatResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        var answer = service.chat(request.conversationId(), request.message());
        return ResponseEntity.ok(ChatResponse.toResponse(request.conversationId(), answer));
    }
}
