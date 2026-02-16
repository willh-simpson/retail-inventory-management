package com.retail.inventory.inventory_service.application.service;

import com.retail.inventory.common.messaging.InventoryReservationStatus;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.api.dto.order.request.ReservationRequest;
import com.retail.inventory.inventory_service.api.dto.order.response.ReservationResponse;
import com.retail.inventory.inventory_service.api.dto.order.request.CommitRequest;
import com.retail.inventory.inventory_service.api.dto.inventory.request.InventoryRequest;
import com.retail.inventory.inventory_service.api.dto.order.response.CommitResponse;
import com.retail.inventory.inventory_service.application.exception.ItemNotFoundException;
import com.retail.inventory.inventory_service.application.exception.ItemProcessingException;
import com.retail.inventory.inventory_service.application.exception.ValidationException;
import com.retail.inventory.inventory_service.domain.model.order.metadata.ReservationStatus;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.InventoryAvailabilityUpdatedEventProducer;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.order.InventoryReservationEventProducer;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.order.ReservationReleasedEventProducer;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.order.StockCommittedEventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.inventory.InventoryAvailabilityUpdatedEvent;
import com.retail.inventory.inventory_service.infrastructure.model.inventory.InventorySnapshot;
import com.retail.inventory.inventory_service.domain.model.inventory.InventoryItem;
import com.retail.inventory.inventory_service.domain.model.inventory.Product;
import com.retail.inventory.inventory_service.domain.model.order.ReservedInventory;
import com.retail.inventory.inventory_service.infrastructure.model.order.InventoryReservationEvent;
import com.retail.inventory.inventory_service.domain.repository.inventory.InventoryRepository;
import com.retail.inventory.inventory_service.domain.repository.inventory.ProductRepository;
import com.retail.inventory.inventory_service.domain.repository.order.ReservedInventoryRepository;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.InventoryEventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.order.StockCommitmentFailedEvent;
import com.retail.inventory.inventory_service.infrastructure.model.order.StockCommittedEvent;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * implement application to server connection with "inventory" table in postgres db
 */
@Service
public class InventoryService {
    private final InventoryRepository invRepo;
    private final ProductRepository productRepo;
    private final ReservedInventoryRepository reserveRepo;

    private final InventoryEventProducer invEventProducer;
    private final InventoryReservationEventProducer reserveEventProducer;
    private final ReservationReleasedEventProducer releasedEventProducer;
    private final StockCommittedEventProducer commitEventProducer;
    private final InventoryAvailabilityUpdatedEventProducer availabilityUpdatedEventProducer;

    public InventoryService(
            InventoryRepository invRepo,
            ProductRepository productRepo,
            ReservedInventoryRepository reservedRepo,
            InventoryEventProducer invEvent,
            InventoryReservationEventProducer reserveEventProducer,
            ReservationReleasedEventProducer releasedEventProducer,
            StockCommittedEventProducer commitEventProducer,
            InventoryAvailabilityUpdatedEventProducer availabilityUpdatedEventProducer
    ) {
        this.invRepo = invRepo;
        this.productRepo = productRepo;
        this.reserveRepo = reservedRepo;

        this.invEventProducer = invEvent;
        this.reserveEventProducer = reserveEventProducer;
        this.releasedEventProducer = releasedEventProducer;
        this.commitEventProducer = commitEventProducer;
        this.availabilityUpdatedEventProducer = availabilityUpdatedEventProducer;
    }

    private InventoryItem fromRequestDto(InventoryRequest req) {
        Product product = productRepo
                .findById(req.productId())
                .orElseThrow(() ->
                        new ItemNotFoundException(
                                ItemNotFoundException.ITEM_PRODUCT,
                                ItemNotFoundException.TYPE_ID,
                                req.productId().toString()
                        )
                );

        return new InventoryItem(req.id(), product, req.quantity(), req.location(), req.lastUpdated());
    }

    /**
     * return inventory information for a specific product
     *
     * @param productId product to request inventory information
     * @return matching inventory or throw error if not found
     */
    public InventoryItem getInventoryItem(Long productId) {
        return invRepo
                .findByProductId(productId)
                .orElseThrow(() ->
                        new ItemNotFoundException(
                                ItemNotFoundException.ITEM_INVENTORY,
                                ItemNotFoundException.TYPE_ID,
                                productId.toString()
                        )
                );
    }

    public InventoryItem getInventoryItemBySku(String productSku) {
        return invRepo.findByProductSku(productSku)
                .orElseThrow(() ->
                        new ItemNotFoundException(
                                ItemNotFoundException.ITEM_INVENTORY,
                                ItemNotFoundException.TYPE_SKU,
                                productSku
                        )
                );
    }

    /**
     * return all inventory information for each product
     *
     * @return list of all inventory for all mapped products
     */
    public List<InventoryItem> getAllInventory() {
        return invRepo.findAll();
    }

    /**
     * add inventory information for a product
     *
     * @param req inventory information to add
     * @return inventory item upon successful
     */
    public InventoryItem addInventoryItem(InventoryRequest req) {
        InventoryItem item = fromRequestDto(req);
        InventoryItem savedItem = invRepo.save(item);

        invEventProducer.publish(
                InventorySnapshot.fromEntity(
                        savedItem,
                        getAvailableQuantity(savedItem.getProduct().getSku())
                ),
                EventType.INVENTORY_CREATED);

        return savedItem;
    }

    @Transactional
    public ReservationResponse reserveStock(ReservationRequest req) {
        List<ReservedInventory> existingReservations = reserveRepo.findByOrderId(req.orderId());
        for (ReservedInventory item : existingReservations) {
            if (item.getStatus() == ReservationStatus.RESERVED) {
                item.release();
                reserveRepo.save(item);
            }
        }

        if (req.items() == null || req.items().isEmpty()) {
            throw new ValidationException(
                    ValidationException.INVENTORY_RESERVATION,
                    ValidationException.EMPTY_LIST
            );
        }

        Set<String> seenItems = new HashSet<>();
        for (ReservationRequest.ReservationLineItem item : req.items()) {
            if (item.quantity() <= 0) {
                throw new ValidationException(
                        ValidationException.INVENTORY_RESERVATION_ITEM,
                        ValidationException.EMPTY_QUANTITY,
                        String.valueOf(item.quantity())
                );
            }

            if (!seenItems.add(item.sku())) {
                throw new ValidationException(
                        ValidationException.INVENTORY_RESERVATION_ITEM,
                        ValidationException.DUPLICATE_ITEM,
                        item.sku()
                );
            }
        }

        // build list of problematic items
        List<InventoryItem> badProducts = new ArrayList<>();

        for (ReservationRequest.ReservationLineItem item : req.items()) {
            InventoryItem product = invRepo.findByProductSku(item.sku())
                    .orElse(InventoryItem.doesNotExist(item.sku(), item.quantity()));

            if (product.getId() == -1 || getAvailableQuantity(item.sku()) < item.quantity()) {
                badProducts.add(product);
            }
        }

        if (!badProducts.isEmpty()) {
            return ReservationResponse.badRequest(req.orderId(), badProducts);
        }

        // persist to ReservedInventoryRepository
        List<ReservedInventory> reservations = new ArrayList<>();
        for (ReservationRequest.ReservationLineItem item : req.items()) {
            reservations.add(
                    new ReservedInventory(
                            req.orderId(),
                            item.sku(),
                            item.quantity()
                    )
            );

            availabilityUpdatedEventProducer.publish(
                    new InventoryAvailabilityUpdatedEvent(
                            item.sku(),
                            getAvailableQuantity(item.sku()),
                            item.quantity()
                    )
            );
        }

        reserveRepo.saveAll(reservations);

        // emit kafka event
        reserveEventProducer.publish(new InventoryReservationEvent(
                req.orderId(),
                reservations
                        .stream()
                        .map(r -> new InventoryReservationEvent.ReservationLineItem(r.getSku(), r.getQuantity()))
                        .toList()
        ));

        return new ReservationResponse(
                req.orderId(),
                true,
                InventoryReservationStatus.SUCCESS,
                reservations
                        .stream()
                        .map(r -> new ReservationResponse.ReservationLineItem(r.getSku(), r.getQuantity()))
                        .toList(),
                Collections.emptyMap()
        );
    }

    @Transactional
    public void releaseReservation(Long orderId, String reason) {
        List<ReservedInventory> reservations = reserveRepo.findByOrderId(orderId);

        boolean wasReleased = false;
        for (ReservedInventory item : reservations) {
            if (item.getStatus() == ReservationStatus.COMMITTED || item.getStatus() == ReservationStatus.RELEASED) {
                continue;
            }

            // grabbing available quantity before releasing allows for simpler calculations for availability event producer
            int availableQuantity = getAvailableQuantity(item.getSku());

            item.release();
            reserveRepo.save(item);

            availabilityUpdatedEventProducer.publish(
                    new InventoryAvailabilityUpdatedEvent(
                            item.getSku(),
                            availableQuantity + item.getQuantity(),
                            availableQuantity - item.getQuantity()
                    )
            );

            wasReleased = true;
        }

        if (wasReleased) {
            releasedEventProducer.publish(
                    orderId,
                    reason
            );
        }
    }

    @Transactional
    public CommitResponse commitStock(CommitRequest req) {
        List<ReservedInventory> reservations = reserveRepo.findByOrderId(req.orderId());

        if (reservations.isEmpty()) {
            throw new ItemNotFoundException(
                    ItemNotFoundException.ITEM_RESERVATION,
                    ItemNotFoundException.TYPE_ORDER_ID,
                    req.orderId().toString()
            );
        }

        // return map->list of items that could not be processed to communicate all failures with frontend
        List<ReservedInventory> goodItems = new ArrayList<>(); // items already committed or released will not trigger a failure unless entire order is affected. this list is necessary to ensure committed or released items are not processed
        List<InventoryItem> alreadyCommittedItems = new ArrayList<>();
        List<InventoryItem> alreadyReleased = new ArrayList<>();
        List<InventoryItem> badItems = new ArrayList<>();

        boolean containsDneItems = false;
        boolean containsInsufficientStockItems = false;
        for (ReservedInventory reservedItem : reservations) {
            if (reservedItem.getStatus() == ReservationStatus.COMMITTED) {
                alreadyCommittedItems.add(reservationToItem(reservedItem));

                continue;
            }
            if (reservedItem.getStatus() == ReservationStatus.RELEASED) {
                alreadyReleased.add(reservationToItem(reservedItem));

                continue;
            }

            InventoryItem item = invRepo.findByProductSku(reservedItem.getSku())
                    .orElse(InventoryItem.doesNotExist(reservedItem.getSku(), reservedItem.getQuantity()));

            if (Objects.equals(item.getId(), InventoryItem.DNE_ID)) {
                badItems.add(item);
                containsDneItems = true;

                continue;
            }

            if (item.getQuantity() < reservedItem.getQuantity()) {
                badItems.add(item);
                containsInsufficientStockItems = true;

                continue;
            }

            goodItems.add(reservedItem);
        }

        // if inventory has already been committed then treat it as successful,
        // but updatedQuantities should be an empty list in order to signal the items were already committed
        if (alreadyCommittedItems.size() == reservations.size()) {
            commitEventProducer.publish(
                    new StockCommittedEvent(
                            req.orderId(),
                            Collections.emptyList()
                    )
            );

            return new CommitResponse(
                    req.orderId(),
                    true,
                    Collections.emptyList(),
                    Collections.emptyMap()
            );
        }
        // only throw if every item in reservation was released
        if (alreadyReleased.size() == reservations.size()) {
            throw new ItemProcessingException(
                    ItemProcessingException.ITEM_RESERVATION,
                    ItemProcessingException.ALREADY_RELEASED,
                    req.orderId().toString()
            );
        }

        if (!badItems.isEmpty()) {
            String failureReason;
            if (containsInsufficientStockItems && containsDneItems) {
                failureReason = StockCommitmentFailedEvent.INSUFFICIENT_AND_NOT_FOUND;
            } else if (containsInsufficientStockItems) {
                failureReason = StockCommitmentFailedEvent.INSUFFICIENT_INVENTORY;
            } else {
                failureReason = StockCommitmentFailedEvent.ITEMS_NOT_FOUND;
            }

            commitEventProducer.publish(
                    new StockCommitmentFailedEvent(
                            req.orderId(),
                            failureReason
                    )
            );

            return CommitResponse.badRequest(
                    req.orderId(),
                    badItems
            );
        }

        // deduct real inventory now, only from good items within reservation
        List<CommitResponse.CommitLineItem> updatedQuantities = new ArrayList<>();
        for (ReservedInventory reservedItem : goodItems) {
            InventoryItem item = invRepo.findByProductSku(reservedItem.getSku())
                    // product existing was already validated so this should never be reached
                    .orElseThrow(() ->
                            new ItemNotFoundException(
                                    ItemNotFoundException.ITEM_INVENTORY,
                                    ItemNotFoundException.TYPE_SKU,
                                    reservedItem.getSku()
                            )
                    );

            item.setQuantity(item.getQuantity() - reservedItem.getQuantity());
            invRepo.save(item);

            reservedItem.commit();
            reserveRepo.save(reservedItem);

            updatedQuantities.add(
                    new CommitResponse.CommitLineItem(
                            reservedItem.getSku(), // item.getProduct().getSku() adds extra queries
                            item.getQuantity()
                    )
            );

            int availableQuantity = getAvailableQuantity(reservedItem.getSku());
            availabilityUpdatedEventProducer.publish(
                    new InventoryAvailabilityUpdatedEvent(
                            reservedItem.getSku(),
                            availableQuantity,
                            item.getQuantity() - availableQuantity
                    )
            );
        }

        commitEventProducer.publish(
                new StockCommittedEvent(
                        req.orderId(),
                        updatedQuantities
                                .stream()
                                .map(item ->
                                        new StockCommittedEvent.CommitLineItem(
                                                item.sku(),
                                                item.quantity()
                                        )
                                )
                                .toList()
                )
        );

        return new CommitResponse(
                req.orderId(),
                true,
                updatedQuantities,
                Collections.emptyMap()
        );
    }

    @Transactional
    public InventoryItem replenishInventoryFromWarehouse(String sku, int replenishmentQuantity) {
        if (replenishmentQuantity <= 0) {
            throw new IllegalArgumentException("Replenished quantity must be greater than 0");
        }

        InventoryItem item = invRepo.findByProductSku(sku)
                .orElseThrow(() ->
                        new ItemNotFoundException(
                                ItemNotFoundException.ITEM_INVENTORY,
                                ItemNotFoundException.TYPE_SKU,
                                sku
                        )
                );

        item.setQuantity(item.getQuantity() + replenishmentQuantity);

        return invRepo.save(item);
    }

    public int getAvailableQuantity(String sku) {
        int total = invRepo
                .findByProductSku(sku)
                .orElseThrow(() ->
                        new ItemNotFoundException(
                                ItemNotFoundException.ITEM_INVENTORY,
                                ItemNotFoundException.TYPE_SKU,
                                sku
                        )
                )
                .getQuantity();
        int reserved = reserveRepo.sumActiveReservationsForSku(sku);

        return total - reserved;
    }

    private InventoryItem reservationToItem(ReservedInventory item) {
        return new InventoryItem(
                new Product(
                        item.getSku(),
                        null,
                        null,
                        0,
                        null
                ),
                item.getQuantity(),
                null, // location tag may need to be updated
                item.getCreatedAt()
        );
    }
}
