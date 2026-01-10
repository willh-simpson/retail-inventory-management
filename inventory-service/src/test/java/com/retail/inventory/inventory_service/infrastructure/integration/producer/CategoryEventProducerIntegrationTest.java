package com.retail.inventory.inventory_service.infrastructure.integration.producer;

import com.retail.inventory.inventory_service.domain.model.event.EventVersion;
import com.retail.inventory.inventory_service.domain.repository.event.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.inventory_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.CategoryEventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.inventory.CategorySnapshot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class CategoryEventProducerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private CategoryEventProducer producer;
    @Autowired
    private EventVersionRepository evRepo;

    @Test
    void publish_success() {
        CategorySnapshot snapshot = new CategorySnapshot(
                "test",
                "test desc"
        );

        producer.publish(snapshot);

        EventVersion ev = evRepo
                .findById(
                        EventVersion.makeAggregateKey(
                                EventVersion.CATEGORY, snapshot.name()
                        )
                )
                .orElseThrow();
        assertThat(ev.getVersion()).isEqualTo(1L);
    }
}
