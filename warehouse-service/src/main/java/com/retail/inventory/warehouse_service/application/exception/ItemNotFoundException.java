package com.retail.inventory.warehouse_service.application.exception;

import java.time.LocalDate;

public class ItemNotFoundException extends RuntimeException {
    private static final String INVENTORY_SKU = "Inventory SKU";
    private static final String ORDER_MANIFEST = "Order manifest";
    private static final String FULFILLMENT_SNAPSHOT = "Warehouse fulfillment snapshot";

    private static final String WAREHOUSE_SECTION = "Warehouse section";
    private static final String MANIFEST_SECTION = "Order manifest section";

    public ItemNotFoundException(
            String itemType,
            String itemIdentifier
    ) {
        super(itemType + " not found -> " + itemIdentifier);
    }

    public static ItemNotFoundException inventorySku(String sku) {
        return new ItemNotFoundException(INVENTORY_SKU, sku);
    }

    public static ItemNotFoundException warehouseSection(String sectionCode) {
        return new ItemNotFoundException(WAREHOUSE_SECTION, sectionCode);
    }

    public static ItemNotFoundException warehouseSection(Long sectionId) {
        return new ItemNotFoundException(WAREHOUSE_SECTION, sectionId.toString());
    }

    public static ItemNotFoundException orderManifest(String manifestId) {
        return new ItemNotFoundException(ORDER_MANIFEST, manifestId);
    }

    public static ItemNotFoundException orderManifest(String storeId, LocalDate orderDate) {
        return new ItemNotFoundException(ORDER_MANIFEST, storeId + "-" + orderDate);
    }

    public static ItemNotFoundException manifestSection(String manifestSectionId) {
        return new ItemNotFoundException(MANIFEST_SECTION, manifestSectionId);
    }

    public static ItemNotFoundException fulfillmentSnapshot(String snapshotId) {
        return new ItemNotFoundException(FULFILLMENT_SNAPSHOT, snapshotId);
    }

    public static ItemNotFoundException fulfillmentSnapshot(String storeId, LocalDate orderDate) {
        return new ItemNotFoundException(FULFILLMENT_SNAPSHOT, storeId + "-" + orderDate);
    }
}
