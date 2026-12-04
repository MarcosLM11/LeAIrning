package dev.marcos.sourceservice;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SourceRepository extends JpaRepository<Source, UUID> {

    Page<Source> findByNotebookIdAndOwnerId(UUID notebookId, String ownerId, Pageable pageable);

    Optional<Source> findByIdAndOwnerId(UUID id, String ownerId);
}
