package dev.marcos.notebookservice.event;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class KafkaConfig {

    public static final String NOTEBOOK_TOPIC = "leairning.notebook.events.v1";

    @Bean
    NewTopic notebookEvents() {
        return TopicBuilder.name(NOTEBOOK_TOPIC).build();
    }
}
