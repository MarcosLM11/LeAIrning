package dev.marcos.notebookservice.notebook;

import dev.marcos.notebookservice.notebook.NotebookDTOs.NotebookRequest;
import dev.marcos.notebookservice.notebook.NotebookDTOs.NotebookResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.UUID;
import static dev.marcos.notebookservice.notebook.NotebookDTOs.NotebookResponse.toResponse;

@RestController
@RequestMapping("/api/v1/notebooks")
@RequiredArgsConstructor
class NotebookController {

    private final NotebookService service;

    @GetMapping
    List<NotebookResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.findAll(jwt.getSubject()).stream()
                .map(NotebookResponse::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    NotebookResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return toResponse(service.get(jwt.getSubject(), id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    NotebookResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NotebookRequest request) {
        return toResponse(service.create(jwt.getSubject(), request.title()));
    }
}
