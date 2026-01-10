package com.retail.inventory.inventory_service.infrastructure.integration.producer;

import com.retail.inventory.inventory_service.domain.model.event.EventVersion;
import com.retail.inventory.inventory_service.domain.repository.event.EventVersionRepository;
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
                "aisle 1",
                Instant.now()
        );

        producer.publish(snapshot);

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
