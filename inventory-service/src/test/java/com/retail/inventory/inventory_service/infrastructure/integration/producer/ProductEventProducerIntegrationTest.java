package com.retail.inventory.inventory_service.infrastructure.integration.producer;

import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.inventory_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.ProductEventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.inventory.ProductSnapshot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class ProductEventProducerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private ProductEventProducer producer;
    @Autowired
    private EventVersionRepository evRepo;

    @Test
    void publish_success() {
        ProductSnapshot snapshot = new ProductSnapshot(
                "00589837",
                "test",
                "test desc",
                9.99,
                Map.of("category", "test cat")
        );

        producer.publish(snapshot, EventType.PRODUCT_CREATED);

        EventVersion ev = evRepo
                .findById(
                        EventVersion.makeAggregateKey(
                                EventVersion.PRODUCT, snapshot.sku()
                        )
                )
                .orElseThrow();
        assertThat(ev.getVersion()).isEqualTo(1L);
    }
}
