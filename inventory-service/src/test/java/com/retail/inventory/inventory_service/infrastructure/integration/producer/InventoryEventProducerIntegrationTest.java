package com.retail.inventory.inventory_service.infrastructure.integration.producer;

import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.inventory_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.InventoryEventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.inventory.InventorySnapshot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class InventoryEventProducerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private InventoryEventProducer producer;
    @Autowired
    private EventVersionRepository evRepo;

    @Test
    void publish_success() {
        InventorySnapshot snapshot = new InventorySnapshot(
                1L,
                "00589837",
                10,
                8,
                InventorySnapshot.getReservedQuantity(10, 8),
                "aisle 1",
                Instant.now()
        );

        producer.publish(snapshot, EventType.INVENTORY_CREATED);

        EventVersion ev = evRepo
                .findById(
                        EventVersion.makeAggregateKey(
                            EventVersion.INVENTORY, snapshot.productSku()
                        )
                )
                .orElseThrow();
        assertThat(ev.getVersion()).isEqualTo(1L);
    }
}
