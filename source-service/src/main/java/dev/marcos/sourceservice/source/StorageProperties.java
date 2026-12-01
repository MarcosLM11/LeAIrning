package dev.marcos.sourceservice.source;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import java.time.Duration;

@ConfigurationProperties("leairning.storage")
record StorageProperties(
        String endpoint,
        String publicEndpoint,
        String accessKey,
        String secretKey,
        String bucket,
        DataSize maxSize,
        Duration urlTtl
) {}