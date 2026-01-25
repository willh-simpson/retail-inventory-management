package com.retail.inventory.inventory_service.infrastructure.messaging.producer.order;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.EventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.order.StockCommitmentFailedEvent;
import com.retail.inventory.inventory_service.infrastructure.model.order.StockCommittedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Component
public class StockCommittedEventProducer extends EventProducer {
    private final KafkaTemplate<String, Envelope<?>> kafka;

    @Value("${spring.kafka.topics.stockCommitted}")
    private String successTopic;
    @Value("${spring.kafka.topics.stockCommitmentFailed}")
    private String failureTopic;

    public StockCommittedEventProducer(KafkaTemplate<String, Envelope<?>> kafka, EventVersionRepository evRepo) {
        super(evRepo);
        this.kafka = kafka;
    }

    @Transactional
    public void publish(StockCommittedEvent commit) {
        EventLineItem event = incrementVersion(EventVersion.COMMITMENT, commit.orderId().toString());

        kafka.send(
                successTopic,
                commit.orderId().toString(),
                new Envelope<>(
                        UUID.randomUUID().toString(),
                        EventType.INVENTORY_COMMITTED,
                        event.aggregateKey(),
                        event.version(),
                        Instant.now(),
                        commit
                )
        );
    }

    @Transactional
    public void publish(StockCommitmentFailedEvent failedCommit) {
        EventLineItem event = incrementVersion(EventVersion.COMMITMENT_FAILED, failedCommit.orderId().toString());

        kafka.send(
                failureTopic,
                failedCommit.orderId().toString(),
                new Envelope<>(
                        UUID.randomUUID().toString(),
                        EventType.INVENTORY_COMMITMENT_FAILED,
                        event.aggregateKey(),
                        event.version(),
                        Instant.now(),
                        failedCommit
                )
        );
    }
}
