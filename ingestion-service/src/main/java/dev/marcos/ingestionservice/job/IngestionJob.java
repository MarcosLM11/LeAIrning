package dev.marcos.ingestionservice.job;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity @Builder
@Getter @Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(
        name = "ingestion_jobs",
        uniqueConstraints = @UniqueConstraint(columnNames = {"source_id", "content_hash", "pipeline_version"})
)
public class IngestionJob {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "source_id", nullable = false, updatable = false)
    private UUID sourceId;

    @Column(name = "content_hash", nullable = false, updatable = false, length = 64)
    private String contentHash;

    @Column(name = "pipeline_version", nullable = false, updatable = false, length = 20)
    private String pipelineVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private JobStatus status;

    private int attempts;

    private String contentKey;

    private int chunkCount;

    @Column(length = 64)
    private String contentSha256;

    private Integer pageCount;

    @Column(length = 20)
    private String language;

    @CreationTimestamp
    private Instant createdAt;
    @UpdateTimestamp
    private Instant updatedAt;
}
