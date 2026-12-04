package dev.marcos.sourceservice.event;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.core.JacksonException;

@Configuration
@EnableScheduling
public class KafkaConfig {

    public static final String SOURCE_TOPIC = "leairning.source.events.v1";
    public static final String INGESTION_TOPIC = "leairning.ingestion.events.v1";
    public static final String NOTEBOOK_TOPIC = "leairning.notebook.events.v1";

    private static final long RETRY_MILLIS = 5000;

    @Bean
    NewTopic sourceEvents() {
        return TopicBuilder.name(SOURCE_TOPIC).build();
    }

    @Bean
    DefaultErrorHandler errorHandler() {
        var handler = new DefaultErrorHandler(new FixedBackOff(RETRY_MILLIS, FixedBackOff.UNLIMITED_ATTEMPTS));
        handler.addNotRetryableExceptions(JacksonException.class, IllegalArgumentException.class);
        return handler;
    }
}
