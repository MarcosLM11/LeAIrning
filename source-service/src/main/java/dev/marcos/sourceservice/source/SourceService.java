package dev.marcos.sourceservice.source;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import static dev.marcos.sourceservice.source.Status.PENDING_UPLOAD;

@Service
@RequiredArgsConstructor
class SourceService {

    private final SourceRepository repository;
    private final StorageService storage;
    private final StorageProperties props;
    private final RestClient notebookClient;

    @Transactional
    Source register(Jwt jwt, UUID notebookId, String name, String contentType, long sizeBytes) {
        checkSize(sizeBytes);
        checkNotebook(jwt, notebookId);
        var id = UUID.randomUUID();
        var objectKey = "notebooks/%s/sources/%s".formatted(notebookId, id);
        return repository.save(
                new Source(id, notebookId, jwt.getSubject(), name, contentType, sizeBytes, objectKey, PENDING_UPLOAD, Instant.now())
        );
    }

    String uploadUrl(Source source) {
        return storage.presignUpload(source.getObjectKey());
    }

    @Transactional
    Source completeUpload(String ownerId, UUID id) {
        var source = repository.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Source not found"));
        long size = storage.sizeOf(source.getObjectKey()).orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Upload not found"));
        checkSize(size);
        source.markRegistered(size);
        return source;
    }

    @Transactional(readOnly = true)
    List<Source> findByNotebook(String ownerId, UUID notebookId) {
        return repository.findByNotebookIdAndOwnerIdOrderByCreatedAtDesc(notebookId, ownerId);
    }

    private void checkSize(long sizeBytes) {
        if (sizeBytes > props.maxSize().toBytes()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File too large");
        }
    }

    private void checkNotebook(Jwt jwt, UUID notebookId) {
        notebookClient.get()
                .uri("/api/v1/notebooks/{id}", notebookId)
                .headers(h -> h.setBearerAuth(jwt.getTokenValue()))
                .retrieve()
                .onStatus(status -> status.value() == 404, (_, _) -> {
                    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Notebook not found");
                })
                .toBodilessEntity();
    }

}
