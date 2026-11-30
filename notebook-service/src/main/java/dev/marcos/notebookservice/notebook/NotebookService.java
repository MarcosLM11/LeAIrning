package dev.marcos.notebookservice.notebook;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
class NotebookService {

    private final NotebookRepository repository;

    NotebookService(NotebookRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    List<Notebook> findAll(String ownerId) {
        return repository.findByOwnerIdOrderByCreatedAtDesc(ownerId);
    }

    @Transactional(readOnly = true)
    Notebook get(String ownerId, UUID id) {
        return repository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new NotebookNotFoundException(id));
    }

    @Transactional
    Notebook create(String ownerId, String title) {
        return repository.save(new Notebook(null, ownerId, title, Instant.now()));
    }

}
