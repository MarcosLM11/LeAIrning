package dev.marcos.ingestionservice.job;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface IngestionJobRepository extends JpaRepository<IngestionJob, UUID> {

    Optional<IngestionJob> findBySourceIdAndContentHashAndPipelineVersion(
            UUID sourceId,
            String contentHash,
            String pipelineVersion
    );
}
