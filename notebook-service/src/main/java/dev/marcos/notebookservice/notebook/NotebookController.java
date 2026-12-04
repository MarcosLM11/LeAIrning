package dev.marcos.notebookservice.notebook;

import dev.marcos.notebookservice.notebook.NotebookDTOs.NotebookRequest;
import dev.marcos.notebookservice.notebook.NotebookDTOs.NotebookResponse;
import dev.marcos.notebookservice.notebook.NotebookDTOs.NotebookUpdateRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notebooks")
@RequiredArgsConstructor
public class NotebookController {

    private final NotebookService service;

    @GetMapping
    public ResponseEntity<Page<NotebookResponse>> getNotebooks(
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(
                service.getNotebooks(jwt.getSubject(), pageable)
                        .map(NotebookResponse::toResponse)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<NotebookResponse> getNotebook(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ResponseEntity.of(service.getNotebook(id, jwt.getSubject()).map(NotebookResponse::toResponse));
    }

    @PostMapping
    public ResponseEntity<NotebookResponse> createNotebook(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody NotebookRequest request
    ) {
        var notebook = service.createNotebook(NotebookRequest.toNotebook(request, jwt));
        return ResponseEntity.status(HttpStatus.CREATED).body(NotebookResponse.toResponse(notebook));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<NotebookResponse> updateNotebook(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody NotebookUpdateRequest request
    ) {
        return ResponseEntity.of(
                service.updateNotebook(id, jwt.getSubject(), NotebookUpdateRequest.toChanges(request))
                        .map(NotebookResponse::toResponse)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNotebook(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.deleteNotebook(id, jwt.getSubject());
        return ResponseEntity.noContent().build();
    }
}
