package com.retail.inventory.catalog_service.domain.model.version;

/**
 * if CatalogItem projections change after deployment, versioning needs to be applied in order to segregate old + new projections.
 * this should be updated each time refactors are made to CatalogItem where older versions may cause problems after updating.
 */
public final class CatalogProjection {
    public static final int VERSION = 1;

    private CatalogProjection() { }
}
