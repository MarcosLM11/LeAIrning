package dev.marcos.ingestionservice.ingestion;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.support.converter.RecordMessageConverter;
import org.springframework.kafka.support.converter.StringJacksonJsonMessageConverter;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class KafkaConfig {

    @Bean
    RecordMessageConverter messageConverter() {
        return new StringJacksonJsonMessageConverter();
    }

    @Bean
    NewTopic ingestionProgress() {
        return TopicBuilder.name(IngestionPublisher.PROGRESS_TOPIC).build();
    }

    @Bean
    NewTopic ingestionEvents() {
        return TopicBuilder.name(IngestionPublisher.TOPIC).build();
    }
}
