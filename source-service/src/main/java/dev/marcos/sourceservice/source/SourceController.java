package dev.marcos.sourceservice.source;

import dev.marcos.sourceservice.source.SourceDTOs.SourceRequest;
import dev.marcos.sourceservice.source.SourceDTOs.SourceResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.UUID;
import static dev.marcos.sourceservice.source.SourceDTOs.SourceResponse.toResponse;

@RestController
@RequiredArgsConstructor
class SourceController {

    private final SourceService service;

    @PostMapping("/api/v1/notebooks/{notebookId}/sources")
    @ResponseStatus(HttpStatus.CREATED)
    SourceResponse register(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID notebookId,
            @Valid @RequestBody SourceRequest request
    ) {
        var source = service.register(jwt, notebookId, request.name(), request.contentType(), request.sizeBytes());
        return toResponse(source, service.uploadUrl(source));
    }

    @PostMapping("/api/v1/sources/{id}/upload-complete")
    SourceResponse uploadComplete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        var source = service.completeUpload(jwt.getSubject(), id);
        return toResponse(source);
    }

    @GetMapping("/api/v1/notebooks/{notebookId}/sources")
    List<SourceResponse> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID notebookId) {
        return service.findByNotebook(jwt.getSubject(), notebookId).stream()
                .map(SourceResponse::toResponse)
                .toList();
    }

}
