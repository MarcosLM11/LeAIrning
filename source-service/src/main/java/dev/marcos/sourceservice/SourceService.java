package dev.marcos.sourceservice;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SourceService {

    private final SourceRepository repository;
    private final NotebookClient notebooks;
    private final SourceStorage storage;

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
        return Optional.of(repository.save(source));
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
        return repository.findByIdAndOwnerId(id, ownerId).map(this::confirm);
    }

    // shortcut: an upload URL used after the delete leaves an orphan, add a bucket lifecycle rule on uploads/
    public void deleteSource(UUID id, String ownerId) {
        repository.findByIdAndOwnerId(id, ownerId).ifPresent(source -> {
            storage.deleteAll(source.getId());
            repository.delete(source);
        });
    }

    private Source confirm(Source source) {
        if (source.getStatus() == SourceStatus.REGISTERED) {
            return source;
        }
        var size = storage.promoteUpload(source.getId())
                .orElseThrow(() -> new UploadRejectedException("The file has not been uploaded"));
        if (size != source.getSizeBytes()) {
            storage.deleteAll(source.getId());
            throw new UploadRejectedException("The uploaded size does not match the declared one");
        }
        source.setStatus(SourceStatus.REGISTERED);
        var saved = repository.save(source);
        storage.deleteUpload(source.getId());
        return saved;
    }
}
