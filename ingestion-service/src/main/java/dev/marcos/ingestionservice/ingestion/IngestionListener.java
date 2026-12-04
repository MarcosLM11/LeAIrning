package dev.marcos.ingestionservice.ingestion;

import dev.marcos.ingestionservice.ingestion.EventDTOs.IngestionFailed;
import dev.marcos.ingestionservice.ingestion.EventDTOs.SourceRegistered;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class IngestionListener {

    public static final String SOURCE_TOPIC = "leairning.source.events.v1";
    public static final String DEAD_LETTER_TOPIC = SOURCE_TOPIC + ".dlt";

    private final IngestionService service;
    private final IngestionPublisher publisher;

    @RetryableTopic(
            attempts = "5",
            backOff = @BackOff(delay = 10_000, multiplier = 5, maxDelay = 20 * 60_000),
            exclude = PermanentIngestionException.class,
            traversingCauses = "true",
            retryTopicSuffix = "-retry",
            dltTopicSuffix = ".dlt",
            topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE
    )
    @KafkaListener(topics = SOURCE_TOPIC)
    public void onSourceRegistered(SourceRegistered event) {
        publisher.publish(event.sourceId(), service.ingest(event));
    }

    @DltHandler
    public void onDeadLetter(ConsumerRecord<String, String> record) {
        log.error("Gave up on source {}", record.key());
        UUID sourceId;
        try {
            sourceId = UUID.fromString(String.valueOf(record.key()));
        } catch (IllegalArgumentException _) {
            return;
        }
        publisher.publish(sourceId, new IngestionFailed(sourceId, "The file could not be processed"));
    }
}
