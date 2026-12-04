package dev.marcos.sourceservice.source;

import dev.marcos.sourceservice.notebook.NotebookClient;
import dev.marcos.sourceservice.storage.SourceStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SourceService {

    private final SourceRepository repository;
    private final NotebookClient notebooks;
    private final SourceStorage storage;
    private final SourceRegistrar registrar;

    public Optional<Page<Source>> getSources(UUID notebookId, String ownerId, String token, Pageable pageable) {
        if (!notebooks.exists(notebookId, token)) {
            return Optional.empty();
        }
        return Optional.of(repository.findByNotebookIdAndOwnerId(notebookId, ownerId, pageable));
    }

    public Optional<Source> createSource(Source source, String token) {
        if (!notebooks.exists(source.getNotebookId(), token)) {
            return Optional.empty();
        }
        return Optional.of(registrar.create(source));
    }

    public Optional<String> uploadUrl(Source source) {
        return Optional.of(source)
                .filter(pending -> pending.getStatus() == SourceStatus.PENDING_UPLOAD)
                .map(pending -> storage.uploadUrl(pending.getId()));
    }

    public Optional<Source> getSource(UUID id, String ownerId) {
        return repository.findByIdAndOwnerId(id, ownerId);
    }

    public Optional<Source> completeUpload(UUID id, String ownerId) {
        return repository.findByIdAndOwnerId(id, ownerId).flatMap(this::confirm);
    }

    // shortcut: an upload URL used after the delete leaves an orphan, add a bucket lifecycle rule on uploads/
    public void deleteSource(UUID id, String ownerId) {
        repository.findByIdAndOwnerId(id, ownerId).ifPresent(this::delete);
    }

    // shortcut: a source created while its notebook is being deleted survives, add a reconciliation job
    public void notebookDeleted(UUID notebookId, String ownerId) {
        repository.findAllByNotebookIdAndOwnerId(notebookId, ownerId).forEach(this::delete);
    }

    public void documentParsed(UUID id) {
        // FAILED too: a redelivered file may succeed after an earlier failure.
        applyResult(id, SourceStatus.INDEXING, Set.of(SourceStatus.REGISTERED, SourceStatus.FAILED));
    }

    public void ingestionFailed(UUID id) {
        applyResult(id, SourceStatus.FAILED, Set.of(SourceStatus.REGISTERED));
    }

    private void applyResult(UUID id, SourceStatus status, Set<SourceStatus> from) {
        var changed = repository.changeStatus(id, status, from, Instant.now());
        if (changed == 0 && !repository.existsById(id)) {
            storage.deleteAll(id);
        }
    }

    private void delete(Source source) {
        storage.deleteAll(source.getId());
        repository.delete(source);
    }

    private Optional<Source> confirm(Source source) {
        if (source.getStatus() != SourceStatus.PENDING_UPLOAD) {
            return Optional.of(source);
        }
        var size = storage.promoteUpload(source.getId())
                .orElseThrow(() -> new UploadRejectedException("The file has not been uploaded"));
        if (size != source.getSizeBytes()) {
            storage.deleteAll(source.getId());
            throw new UploadRejectedException("The uploaded size does not match the declared one");
        }
        registrar.register(source);
        storage.deleteUpload(source.getId());
        return repository.findById(source.getId());
    }
}
