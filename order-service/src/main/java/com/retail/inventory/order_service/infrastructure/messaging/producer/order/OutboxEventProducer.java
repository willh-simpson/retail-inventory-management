package com.retail.inventory.order_service.infrastructure.messaging.producer.order;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.order_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.order_service.infrastructure.event.model.OutboxEvent;
import com.retail.inventory.order_service.infrastructure.event.model.OutboxStatus;
import com.retail.inventory.order_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.order_service.infrastructure.event.repository.OutboxEventRepository;
import com.retail.inventory.order_service.infrastructure.messaging.producer.EventProducer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
public class OutboxEventProducer extends EventProducer {
    private final OutboxEventRepository outboxRepo;
    private final KafkaTemplate<String, Envelope<?>> kafka;
    private final ObjectMapper mapper;

    public OutboxEventProducer(
            OutboxEventRepository outboxRepo,
            KafkaTemplate<String, Envelope<?>> kafka,
            ObjectMapper mapper,
            EventVersionRepository evRepo
    ) {
        super(evRepo);
        this.outboxRepo = outboxRepo;
        this.kafka = kafka;
        this.mapper = mapper;
    }

    @Transactional
    @Scheduled(fixedDelay = 3000)
    public void publishPendingEvents() {
        List<OutboxEvent> events = outboxRepo.findByStatusOrderByCreatedAtAsc(
                OutboxStatus.PENDING,
                PageRequest.of(0, 100)
        );

        for (OutboxEvent event : events) {
            try {
                EventLineItem eventItem = incrementVersion(EventVersion.OUTBOX_EVENT, event.getAggregateKey());
                byte[] payload = mapper.writeValueAsBytes(event.getPayload());

                Envelope<byte[]> envelope = new Envelope<>(
                        UUID.randomUUID().toString(),
                        event.getEventType(),
                        eventItem.aggregateKey(),
                        eventItem.version(),
                        Instant.now(),
                        payload
                );

                kafka.send(event.getTopic(), event.getAggregateKey(), envelope)
                        .whenComplete((result, ex) -> {
                            if (ex != null) {
                                log.error("Outbox PUBLISH error for id={}", event.getId(), ex);
                                outboxRepo.markFailed(Long.valueOf(event.getId()));
                            } else {
                                outboxRepo.markPublished(Long.valueOf(event.getId()));
                            }
                        });
            } catch (Exception e) {
                log.error("Outbox SERIALIZATION error for id={}", event.getId(), e);
                outboxRepo.markFailed(Long.valueOf(event.getId()));
            }
        }
    }
}
