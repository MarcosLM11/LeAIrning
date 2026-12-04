package dev.marcos.sourceservice.source;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SourceRepository extends JpaRepository<Source, UUID> {

    Page<Source> findByNotebookIdAndOwnerId(UUID notebookId, String ownerId, Pageable pageable);

    List<Source> findAllByNotebookIdAndOwnerId(UUID notebookId, String ownerId);

    Optional<Source> findByIdAndOwnerId(UUID id, String ownerId);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update Source s set s.status = :status, s.updatedAt = :now where s.id = :id and s.status in :from")
    int changeStatus(UUID id, SourceStatus status, Collection<SourceStatus> from, Instant now);
}
