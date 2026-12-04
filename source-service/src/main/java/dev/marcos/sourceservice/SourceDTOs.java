package dev.marcos.sourceservice;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import org.springframework.security.oauth2.jwt.Jwt;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

public class SourceDTOs {

    private static final long MAX_FILE_BYTES = 100L * 1024 * 1024;

    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record SourceResponse(
            UUID id,
            UUID notebookId,
            SourceType type,
            SourceStatus status,
            String name,
            String contentType,
            long sizeBytes,
            String content,
            String uploadUrl,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static SourceResponse toResponse(Source source) {
            return builderFor(source).build();
        }

        public static SourceResponse toDetail(Source source) {
            return builderFor(source).content(source.getContent()).build();
        }

        public static SourceResponse toCreated(Source source, String uploadUrl) {
            return builderFor(source).uploadUrl(uploadUrl).build();
        }

        private static SourceResponseBuilder builderFor(Source source) {
            return SourceResponse.builder()
                    .id(source.getId())
                    .notebookId(source.getNotebookId())
                    .type(source.getType())
                    .status(source.getStatus())
                    .name(source.getName())
                    .contentType(source.getContentType())
                    .sizeBytes(source.getSizeBytes())
                    .createdAt(source.getCreatedAt())
                    .updatedAt(source.getUpdatedAt());
        }
    }

    public record SourceRequest(
            @NotNull SourceType type,
            @NotBlank @Size(max = 255) String name,
            @Size(max = 100) String contentType,
            @Positive @Max(MAX_FILE_BYTES) Long sizeBytes,
            @Size(max = 500_000) String content
    ) {
        @AssertTrue(message = "FILE needs sizeBytes and no content")
        public boolean isValidFile() {
            return type != SourceType.FILE || (sizeBytes != null && content == null);
        }

        @AssertTrue(message = "TEXT needs content")
        public boolean isValidText() {
            return type != SourceType.TEXT || (content != null && !content.isBlank());
        }

        public static Source toSource(SourceRequest request, UUID notebookId, Jwt jwt) {
            var text = request.type() == SourceType.TEXT;
            return Source.builder()
                    .ownerId(jwt.getSubject())
                    .notebookId(notebookId)
                    .type(request.type())
                    .status(text ? SourceStatus.REGISTERED : SourceStatus.PENDING_UPLOAD)
                    .name(request.name())
                    .contentType(text ? "text/plain" : request.contentType())
                    .sizeBytes(text ? request.content().getBytes(StandardCharsets.UTF_8).length : request.sizeBytes())
                    .content(request.content())
                    .build();
        }
    }
}
