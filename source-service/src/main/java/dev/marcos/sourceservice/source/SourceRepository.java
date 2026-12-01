package dev.marcos.sourceservice.source;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface SourceRepository extends JpaRepository<Source, UUID> {

    List<Source> findByNotebookIdAndOwnerIdOrderByCreatedAtDesc(UUID notebookId, String ownerId);
    Optional<Source> findByIdAndOwnerId(UUID id, String ownerId);

}
