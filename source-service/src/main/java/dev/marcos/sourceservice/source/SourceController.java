package dev.marcos.sourceservice.source;

import dev.marcos.sourceservice.source.SourceDTOs.SourceRequest;
import dev.marcos.sourceservice.source.SourceDTOs.SourceResponse;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class SourceController {

    private final SourceService service;

    @GetMapping("/notebooks/{notebookId}/sources")
    public ResponseEntity<Page<SourceResponse>> getSources(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID notebookId,
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.of(
                service.getSources(notebookId, jwt.getSubject(), jwt.getTokenValue(), pageable)
                        .map(page -> page.map(SourceResponse::toResponse))
        );
    }

    @PostMapping("/notebooks/{notebookId}/sources")
    public ResponseEntity<SourceResponse> createSource(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID notebookId,
            @Valid @RequestBody SourceRequest request
    ) {
        return service.createSource(SourceRequest.toSource(request, notebookId, jwt), jwt.getTokenValue())
                .map(source -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(SourceResponse.toCreated(source, service.uploadUrl(source).orElse(null))))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/sources/{id}")
    public ResponseEntity<SourceResponse> getSource(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ResponseEntity.of(service.getSource(id, jwt.getSubject()).map(SourceResponse::toDetail));
    }

    @PostMapping("/sources/{id}/upload-complete")
    public ResponseEntity<SourceResponse> completeUpload(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ResponseEntity.of(service.completeUpload(id, jwt.getSubject()).map(SourceResponse::toResponse));
    }

    @DeleteMapping("/sources/{id}")
    public ResponseEntity<Void> deleteSource(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.deleteSource(id, jwt.getSubject());
        return ResponseEntity.noContent().build();
    }
}
