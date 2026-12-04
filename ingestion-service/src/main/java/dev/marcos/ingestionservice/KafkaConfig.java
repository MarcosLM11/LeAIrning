package dev.marcos.ingestionservice;

import dev.marcos.ingestionservice.EventDTOs.IngestionFailed;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.converter.RecordMessageConverter;
import org.springframework.kafka.support.converter.StringJacksonJsonMessageConverter;
import org.springframework.util.backoff.FixedBackOff;
import java.util.UUID;

@Slf4j
@Configuration
public class KafkaConfig {

    private static final long RETRY_MILLIS = 5000;
    private static final long RETRIES = 3;

    @Bean
    RecordMessageConverter messageConverter() {
        return new StringJacksonJsonMessageConverter();
    }

    @Bean
    NewTopic ingestionEvents() {
        return TopicBuilder.name(IngestionPublisher.TOPIC).build();
    }

    @Bean
    DefaultErrorHandler errorHandler(IngestionPublisher publisher) {
        return new DefaultErrorHandler((record, exception) -> {
            log.error("Could not ingest source {}", record.key(), exception);
            UUID sourceId;
            try {
                sourceId = UUID.fromString(String.valueOf(record.key()));
            } catch (IllegalArgumentException _) {
                // Without a source id there is nobody to notify, and failing here would block the partition.
                return;
            }
            publisher.publish(sourceId, new IngestionFailed(sourceId, "The file could not be processed"));
        }, new FixedBackOff(RETRY_MILLIS, RETRIES));
    }
}
