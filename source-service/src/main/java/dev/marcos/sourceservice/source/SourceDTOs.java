package dev.marcos.sourceservice.source;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import java.time.Instant;
import java.util.UUID;

public final class SourceDTOs {

    private SourceDTOs() {
    }

    public record SourceRequest(
            @NotBlank @Size(max = 255) String name,
            @NotBlank @Size(max = 100) String contentType,
            @Positive long sizeBytes
    ) {}

    @Builder
    public record SourceResponse(
            UUID id,
            UUID notebookId,
            String name,
            String contentType,
            long sizeBytes,
            String status,
            Instant createdAt,
            String uploadUrl
    ) {

        static SourceResponse toResponse(Source s) {
            return toResponse(s, null);
        }

        static SourceResponse toResponse(Source s, String uploadUrl) {
            return SourceResponse.builder()
                    .id(s.getId())
                    .notebookId(s.getNotebookId())
                    .name(s.getName())
                    .contentType(s.getContentType())
                    .sizeBytes(s.getSizeBytes())
                    .status(s.getStatus().name())
                    .createdAt(s.getCreatedAt())
                    .uploadUrl(uploadUrl)
                    .build();
        }
    }
}