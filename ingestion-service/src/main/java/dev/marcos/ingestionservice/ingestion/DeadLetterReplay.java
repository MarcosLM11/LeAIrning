package dev.marcos.ingestionservice.ingestion;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.WriteOperation;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.util.Map;
import java.util.Properties;

@Component
@Endpoint(id = "deadletters")
@RequiredArgsConstructor
public class DeadLetterReplay {

    private static final String GROUP = "ingestion-service.dlt-replay";
    private static final Duration POLL = Duration.ofSeconds(1);
    private static final Duration LIMIT = Duration.ofSeconds(30);

    private final ConsumerFactory<String, String> consumers;
    private final KafkaTemplate<String, String> kafka;

    @WriteOperation
    public synchronized Map<String, Integer> replay() {
        var properties = new Properties();
        properties.setProperty(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");

        try (var consumer = consumers.createConsumer(GROUP, null, "-replay", properties)) {
            var partitions = consumer.partitionsFor(IngestionListener.DEAD_LETTER_TOPIC)
                    .stream()
                    .map(info -> new TopicPartition(info.topic(), info.partition()))
                    .toList();
            consumer.assign(partitions);
            return Map.of("replayed", replay(consumer, consumer.endOffsets(partitions)));
        }
    }

    private int replay(Consumer<String, String> consumer, Map<TopicPartition, Long> ends) {
        var replayed = 0;
        var deadline = System.nanoTime() + LIMIT.toNanos();

        while (System.nanoTime() < deadline && ends.entrySet().stream().anyMatch(end -> consumer.position(end.getKey()) < end.getValue())) {
            for (var record : consumer.poll(POLL)) {
                var partition = new TopicPartition(record.topic(), record.partition());
                if (record.offset() >= ends.get(partition)) {
                    continue;
                }
                kafka.send(IngestionListener.SOURCE_TOPIC, record.key(), record.value()).join();
                consumer.commitSync(Map.of(partition, new OffsetAndMetadata(record.offset() + 1)));
                replayed++;
            }
        }
        return replayed;
    }
}
