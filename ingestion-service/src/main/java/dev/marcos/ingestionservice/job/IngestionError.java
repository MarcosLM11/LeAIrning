package dev.marcos.ingestionservice.job;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity @Builder
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "ingestion_errors", indexes = @Index(columnList = "source_id"))
public class IngestionError {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "source_id", nullable = false, updatable = false)
    private UUID sourceId;

    @Column(updatable = false, length = 64)
    private String contentHash;

    @Column(nullable = false, updatable = false, length = 20)
    private String pipelineVersion;

    private boolean permanent;

    @Column(nullable = false, updatable = false, columnDefinition = "text")
    private String message;

    @CreationTimestamp
    private Instant createdAt;
}
