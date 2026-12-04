package dev.marcos.ingestionservice.job;

import dev.marcos.ingestionservice.ingestion.PermanentIngestionException;
import dev.marcos.ingestionservice.ingestion.EventDTOs.DocumentParsed;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class IngestionJournal {

    public static final String PIPELINE_VERSION = "3";
    private final IngestionJobRepository jobs;
    private final IngestionErrorRepository errors;

    public Optional<IngestionJob> succeededJob(UUID sourceId, String contentHash) {
        return find(sourceId, contentHash).filter(job -> job.getStatus() == JobStatus.SUCCEEDED);
    }

    @Transactional
    public void succeeded(String contentHash, DocumentParsed result) {
        var job = attempt(result.sourceId(), contentHash, JobStatus.SUCCEEDED);
        job.setContentKey(result.contentKey());
        job.setContentSha256(result.contentSha256());
        job.setChunkCount(result.chunkCount());
        job.setPageCount(result.pageCount());
        job.setLanguage(result.language());
        jobs.save(job);
    }

    @Transactional
    public void failed(UUID sourceId, String contentHash, RuntimeException failure) {
        if (contentHash != null) {
            jobs.save(attempt(sourceId, contentHash, JobStatus.FAILED));
        }
        var cause = failure.getCause();
        errors.save(IngestionError.builder()
                .sourceId(sourceId)
                .contentHash(contentHash)
                .pipelineVersion(PIPELINE_VERSION)
                .permanent(failure instanceof PermanentIngestionException)
                .message(cause == null ? failure.toString() : failure + ": " + cause)
                .build());
    }

    private IngestionJob attempt(UUID sourceId, String contentHash, JobStatus status) {
        var job = find(sourceId, contentHash).orElseGet(() -> IngestionJob.builder()
                .sourceId(sourceId)
                .contentHash(contentHash)
                .pipelineVersion(PIPELINE_VERSION)
                .build());
        job.setStatus(status);
        job.setAttempts(job.getAttempts() + 1);
        return job;
    }

    private Optional<IngestionJob> find(UUID sourceId, String contentHash) {
        return jobs.findBySourceIdAndContentHashAndPipelineVersion(sourceId, contentHash, PIPELINE_VERSION);
    }
}
