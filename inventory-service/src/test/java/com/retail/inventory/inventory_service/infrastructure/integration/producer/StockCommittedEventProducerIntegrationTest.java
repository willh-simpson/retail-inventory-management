package com.retail.inventory.inventory_service.infrastructure.integration.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.inventory_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.order.StockCommittedEventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.order.StockCommitmentFailedEvent;
import com.retail.inventory.inventory_service.infrastructure.model.order.StockCommittedEvent;
import com.retail.inventory.inventory_service.infrastructure.util.KafkaTestConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class StockCommittedEventProducerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private StockCommittedEventProducer producer;
    @Autowired
    private EventVersionRepository evRepo;
    @Autowired
    private ConsumerFactory<String, Envelope<?>> consumerFactory;
    @Autowired
    private ObjectMapper mapper;

    @Test
    void publishStockCommitted_success() {
        producer.publish(
                new StockCommittedEvent(
                        1L,
                        List.of(
                                new StockCommittedEvent.CommitLineItem(
                                        "00589837",
                                        5
                                )
                        )
                )
        );

        Envelope<?> envelope = KafkaTestConsumer.consumeOne(consumerFactory, topics.stockCommitted());
        StockCommittedEvent payload = mapper.convertValue(envelope.getPayload(), StockCommittedEvent.class);

        assertThat(envelope.getEventType()).isEqualTo(EventType.INVENTORY_COMMITTED);
        assertThat(payload.orderId()).isEqualTo(1L);

        EventVersion ev = evRepo
                .findById(
                        EventVersion.makeAggregateKey(
                                EventVersion.COMMITMENT,
                                "1"
                        )
                )
                .orElseThrow();
        assertThat(ev.getVersion()).isEqualTo(1L);
    }

    @Test
    void publishStockCommitmentFailed_success() {
        producer.publish(
                new StockCommitmentFailedEvent(
                        1L,
                        "INSUFFICIENT_STOCK"
                )
        );

        Envelope<?> envelope = KafkaTestConsumer.consumeOne(consumerFactory, topics.stockCommitmentFailed());
        StockCommitmentFailedEvent payload = mapper.convertValue(envelope.getPayload(), StockCommitmentFailedEvent.class);

        assertThat(envelope.getEventType()).isEqualTo(EventType.INVENTORY_COMMITMENT_FAILED);
        assertThat(payload.orderId()).isEqualTo(1L);

        EventVersion ev = evRepo
                .findById(
                        EventVersion.makeAggregateKey(
                                EventVersion.COMMITMENT_FAILED,
                                "1"
                        )
                )
                .orElseThrow();
        assertThat(ev.getVersion()).isEqualTo(1L);
    }
}
