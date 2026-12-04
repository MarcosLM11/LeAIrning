package dev.marcos.sourceservice.source;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import org.springframework.security.oauth2.jwt.Jwt;
import java.net.URI;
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
            String url,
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
                    .url(source.getUrl())
                    .createdAt(source.getCreatedAt())
                    .updatedAt(source.getUpdatedAt());
        }
    }

    public record SourceRequest(
            @NotNull SourceType type,
            @NotBlank @Size(max = 255) String name,
            @Size(max = 100) String contentType,
            @Positive @Max(MAX_FILE_BYTES) Long sizeBytes,
            @Size(max = 500_000) String content,
            @Size(max = 2048) String url
    ) {
        @AssertTrue(message = "FILE needs sizeBytes and no content or url")
        public boolean isValidFile() {
            return type != SourceType.FILE || (sizeBytes != null && content == null && url == null);
        }

        @AssertTrue(message = "TEXT needs content and no url")
        public boolean isValidText() {
            return type != SourceType.TEXT || (content != null && !content.isBlank() && url == null);
        }

        @AssertTrue(message = "URL needs an http or https url and no content or sizeBytes")
        public boolean isValidUrl() {
            return type != SourceType.URL || (content == null && sizeBytes == null && isWebAddress(url));
        }

        public static Source toSource(SourceRequest request, UUID notebookId, Jwt jwt) {
            var text = request.type() == SourceType.TEXT;
            var file = request.type() == SourceType.FILE;
            return Source.builder()
                    .ownerId(jwt.getSubject())
                    .notebookId(notebookId)
                    .type(request.type())
                    .status(file ? SourceStatus.PENDING_UPLOAD : SourceStatus.REGISTERED)
                    .name(request.name())
                    .contentType(text ? "text/plain" : file ? request.contentType() : null)
                    .sizeBytes(size(request))
                    .content(request.content())
                    .url(request.url())
                    .build();
        }

        private static long size(SourceRequest request) {
            if (request.type() == SourceType.TEXT) {
                return request.content().getBytes(StandardCharsets.UTF_8).length;
            }
            return request.sizeBytes() == null ? 0 : request.sizeBytes();
        }

        private static boolean isWebAddress(String url) {
            if (url == null) {
                return false;
            }

            try {
                var uri = URI.create(url);
                var web = "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
                return web && uri.getHost() != null && uri.getUserInfo() == null;
            } catch (IllegalArgumentException e) {
                return false;
            }
        }
    }
}
