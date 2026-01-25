package com.retail.inventory.order_service.domain.model.document.inventory;

import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@Getter
@Document("inventory_snapshot")
public class InventorySnapshot {
    @Id
    private String id;

    @Setter
    @Field("product_sku")
    private String productSku;
    @Setter
    @Field("quantity")
    private int quantity;
    @Setter
    @Field("location")
    private String location;
    @Setter
    @Field("last_updated")
    private Instant lastUpdated;

    @Field("version")
    private final Long version;

    public InventorySnapshot(String productSku, int quantity, String location, Instant lastUpdated, Long version) {
        this.productSku = productSku;
        this.quantity = quantity;
        this.location = location;
        this.lastUpdated = lastUpdated;
        this.version = version;
    }

    public static InventorySnapshot failure(String productSku, ExceptionVersion failureType) {
        return new InventorySnapshot(
                productSku,
                0,
                "",
                Instant.now(),
                failureType.getVersion()
        );
    }
}
