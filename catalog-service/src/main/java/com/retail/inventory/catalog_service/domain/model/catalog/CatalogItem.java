package com.retail.inventory.catalog_service.domain.model.catalog;

import com.retail.inventory.catalog_service.domain.model.catalog.metadata.ActiveStatus;
import com.retail.inventory.catalog_service.domain.model.catalog.metadata.ItemStatus;
import com.retail.inventory.catalog_service.domain.model.catalog.metadata.StatusDetails;
import com.retail.inventory.catalog_service.domain.model.catalog.metadata.StatusReason;
import com.retail.inventory.catalog_service.domain.model.version.CatalogProjection;
import com.retail.inventory.catalog_service.infrastructure.model.inventory.InventorySnapshot;
import com.retail.inventory.catalog_service.infrastructure.model.inventory.ProductSnapshot;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.List;

@Getter
@NoArgsConstructor
@Document(collection = "catalog")
public class CatalogItem {
    @Id
    private String id;

    @Field("product_sku")
    private String productSku;
    @Setter
    @Field("name")
    private String name;
    @Setter
    @Field("description")
    private String description;
    @Setter
    @Field("location")
    private String location;
    @Setter
    @Field("price")
    private double price;

    @Setter
    @Field("available_quantity")
    private int availableQuantity;
    @Setter
    @Field("reserved_quantity")
    private int reservedQuantity;

    @Setter
    @Field("last_updated")
    private Instant lastUpdated;

    @Setter
    @Field("category_id")
    private String categoryId;
    @Setter
    @Field("category_path")
    private List<String> categoryPath;

    @Setter
    @Field("item_status")
    private ItemStatus status;

    @Field("projection_version")
    private int projectionVersion;


    public static final double UNINITIALIZED_PRICE = -1;
    public static final int UNINITIALIZED_QUANTITY = -1;

    public CatalogItem(
            String productSku,
            String name,
            String description,
            String location,
            double price,
            int availableQuantity,
            int reservedQuantity,
            String categoryId
    ) {
        this.productSku = productSku;
        this.name = name;
        this.description = description;
        this.location = location;
        this.price = price;

        this.availableQuantity = availableQuantity;
        this.reservedQuantity = reservedQuantity;

        this.lastUpdated = Instant.now();

        this.categoryId = categoryId;

        this.status = new ItemStatus(
                ActiveStatus.INACTIVE,
                StatusReason.SOFT_LAUNCH,
                StatusDetails.builder().build()
        );
    }

    public CatalogItem(
            String productSku,
            String name,
            String description,
            String location,
            double price,
            int availableQuantity,
            int reservedQuantity,
            String categoryId,
            List<String> categoryPath
    ) {
        this.productSku = productSku;
        this.name = name;
        this.description = description;
        this.location = location;
        this.price = price;

        this.availableQuantity = availableQuantity;
        this.reservedQuantity = reservedQuantity;

        this.lastUpdated = Instant.now();

        this.categoryId = categoryId;
        this.categoryPath = categoryPath;

        this.status = new ItemStatus(
                ActiveStatus.INACTIVE,
                StatusReason.SOFT_LAUNCH,
                StatusDetails.builder().build()
        );
    }

    /**
     * if InventorySnapshot is received before ProductSnapshot,
     * this will initialize the minimal needed setup for a catalog item.
     * productSku, availableQuantity, reservedQuantity, location, lastUpdated are set properly.
     *
     * @apiNote status is set to INACTIVE & SOFT_LAUNCH because it will have invalid fields such as price and is initially marked as not yet available.
     * @implNote price is set to invalid value {@value #UNINITIALIZED_PRICE} to indicate it does not have a set price.
     * @implNote all other unset fields are initialized but empty so null values aren't attempted to be written to db.
     */
    public CatalogItem(InventorySnapshot snapshot) {
        this.productSku = snapshot.productSku();
        this.availableQuantity = snapshot.availableQuantity();
        this.reservedQuantity = snapshot.reservedQuantity();
        this.location = snapshot.location();

        this.status = new ItemStatus(
                ActiveStatus.INACTIVE,
                StatusReason.SOFT_LAUNCH,
                StatusDetails.builder().build()
        );

        this.name = "";
        this.description = "";
        this.price = UNINITIALIZED_PRICE;
        this.categoryId = "";
        this.categoryPath = List.of();

        setProjectionVersion();
        update();
    }

    /**
     * if ProductSnapshot is received before InventorySnapshot,
     * this will initialize the minimal needed setup for a catalog item.
     * productSku, name, description, price, categoryId, categoryPath, lastUpdated are set properly.
     *
     * @apiNote status is set to INACTIVE & SOFT_LAUNCH because it will have invalid fields such as price and is initially marked as not yet available.
     * @implNote availableQuantity & reservedQuantity are set to {@value #UNINITIALIZED_QUANTITY} to indicate inventory information is not yet available.
     * @implNote all other unset fields are initialized but empty so null values aren't attempted to be written to db.
     */
    public CatalogItem(ProductSnapshot snapshot) {
        this.productSku = snapshot.sku();
        this.name = snapshot.name();
        this.description = snapshot.description();
        this.price = snapshot.price();
        this.categoryId = snapshot.attributes().get("category").toString();
        this.categoryPath = List.of();

        this.status = new ItemStatus(
                ActiveStatus.INACTIVE,
                StatusReason.SOFT_LAUNCH,
                StatusDetails.builder().build()
        );

        this.location = "";
        this.availableQuantity = UNINITIALIZED_QUANTITY;
        this.reservedQuantity = UNINITIALIZED_QUANTITY;

        setProjectionVersion();
        update();
    }

    public void update() {
        lastUpdated = Instant.now();
    }

    /**
     * set all fields from InventorySnapshot to already initialized CatalogItem.
     *
     * @param snapshot received InventorySnapshot from inventory_service
     */
    public void applyInventorySnapshot(InventorySnapshot snapshot) {
        availableQuantity = snapshot.availableQuantity();
        reservedQuantity = snapshot.reservedQuantity();
        location = snapshot.location();
        update();
    }

    public void reconcileAfterInventoryEvent() {
        if (availableQuantity == 0) {
            setInactive(StatusReason.OUT_OF_STOCK);
        }

        update();
    }

    public void applyProductSnapshot(ProductSnapshot snapshot) {
        setName(snapshot.name());
        setDescription(snapshot.description());
        setPrice(snapshot.price());

        if (!categoryId.equals(snapshot.attributes().get("category").toString())) {
            setCategoryId(snapshot.attributes().get("category").toString());
        }

        update();
    }

    public void reconcileAfterProductEvent() {
        if (!isConfigured()) {
            setInactive(StatusReason.SOFT_LAUNCH);
        }

        update();
    }

    public void updateProjectionIfNeeded() {
        if (!isProjectionOutdated())
            return;

        reconcileAfterProductEvent();
        reconcileAfterInventoryEvent();

        this.projectionVersion = CatalogProjection.VERSION;
    }

    public boolean isConfigured() {
        return
                productSku != null && !productSku.isBlank() &&
                name != null && !name.isBlank() &&
                price >= 0 &&
                categoryId != null && !categoryId.isBlank() &&
                categoryPath != null && !categoryPath.isEmpty() &&
                availableQuantity >= 0 &&
                reservedQuantity >= 0 &&
                location != null && !location.isBlank();
    }

    public boolean isSellable() {
        return
                isConfigured() &&
                availableQuantity > 0;
    }

    private void setInactive(StatusReason reason) {
        status.setStatus(ActiveStatus.INACTIVE);
        status.setReason(reason);

        status.update();
    }

    public boolean activate(StatusDetails details) {
        if (isSellable()) {
            status.setStatus(ActiveStatus.ACTIVE);
            status.setReason(StatusReason.IN_STOCK);
            status.setDetails(details);
            status.update();

            return true;
        }

        return false;
    }

    private void setProjectionVersion() {
        projectionVersion = CatalogProjection.VERSION;
    }

    private boolean isProjectionOutdated() {
        return projectionVersion < CatalogProjection.VERSION;
    }
}
