package com.retail.inventory.catalog_service.service.unit;

import com.retail.inventory.catalog_service.application.service.CatalogService;
import com.retail.inventory.catalog_service.application.service.CategoryService;
import com.retail.inventory.catalog_service.domain.model.catalog.CatalogItem;
import com.retail.inventory.catalog_service.domain.model.catalog.metadata.ActiveStatus;
import com.retail.inventory.catalog_service.domain.model.catalog.metadata.StatusDetails;
import com.retail.inventory.catalog_service.domain.model.catalog.metadata.StatusReason;
import com.retail.inventory.catalog_service.domain.model.version.CatalogProjection;
import com.retail.inventory.catalog_service.domain.repository.CatalogRepository;
import com.retail.inventory.catalog_service.infrastructure.model.inventory.InventorySnapshot;
import com.retail.inventory.catalog_service.infrastructure.model.inventory.ProductSnapshot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class CatalogServiceTest {
    @Mock
    private CatalogRepository catalogRepo;
    @Mock
    private CategoryService categoryService;

    @InjectMocks
    private CatalogService catalogService;

    private CatalogItem configuredItem() {
        return new CatalogItem(
                "00010001",
                "product 1",
                "desc",
                "aisle 1",
                9.99,
                5,
                6,
                "category-1",
                List.of(
                        "category-parent-1", "category-1"
                )
        );
    }

    private CatalogItem notSellableItem() {
        return new CatalogItem(
                "00010001",
                "product 1",
                "desc",
                "aisle 1",
                9.99,
                0,
                6,
                "category-1",
                List.of(
                        "category-parent-1", "category-1"
                )
        );
    }

    @Test
    void initializeItemAndPopulate_product_success() {
        ProductSnapshot initialSnapshot = new ProductSnapshot(
                "00010001",
                "product 1",
                "desc",
                9.99,
                Map.of(
                        "category", "category-1"
                )
        );

        when(catalogRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));
        when(categoryService.findPath(anyString()))
                .thenReturn(
                        List.of(
                                "unconfigured_categories", "category-1"
                        )
                );

        CatalogItem item = catalogService.initializeItem(initialSnapshot);

        assertThat(item.getProductSku()).isEqualTo("00010001");
        assertThat(item.getName()).isEqualTo("product 1");
        assertThat(item.getDescription()).isEqualTo("desc");
        assertThat(item.getPrice()).isEqualTo(9.99);
        assertThat(item.getCategoryId()).isEqualTo("category-1");
        assertThat(item.getCategoryPath()).containsExactly(
                "unconfigured_categories", "category-1"
        );

        assertThat(item.getAvailableQuantity()).isEqualTo(CatalogItem.UNINITIALIZED_QUANTITY);
        assertThat(item.getReservedQuantity()).isEqualTo(CatalogItem.UNINITIALIZED_QUANTITY);

        assertThat(item.getStatus().getStatus()).isEqualTo(ActiveStatus.INACTIVE);
        assertThat(item.getProjectionVersion()).isEqualTo(CatalogProjection.VERSION);

        assertThat(item.isConfigured()).isFalse();

        InventorySnapshot nextSnapshot = new InventorySnapshot(
                "00010001",
                5,
                6,
                "aisle 1",
                Instant.now()
        );

        item = catalogService.applyInventorySnapshotToItem(item, nextSnapshot);

        assertThat(item.isConfigured()).isTrue();
    }

    @Test
    void initializeItemAndPopulate_inventory_success() {
        InventorySnapshot initialSnapshot = new InventorySnapshot(
                "00010001",
                5,
                6,
                "aisle 1",
                Instant.now()
        );

        when(catalogRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        CatalogItem item = catalogService.initializeItem(initialSnapshot);

        assertThat(item.getProductSku()).isEqualTo("00010001");
        assertThat(item.getAvailableQuantity()).isEqualTo(5);
        assertThat(item.getReservedQuantity()).isEqualTo(6);
        assertThat(item.getLocation()).isEqualTo("aisle 1");

        assertThat(item.getPrice()).isEqualTo(CatalogItem.UNINITIALIZED_PRICE);
        assertThat(item.getCategoryPath()).isEmpty();

        assertThat(item.getStatus().getStatus()).isEqualTo(ActiveStatus.INACTIVE);
        assertThat(item.getProjectionVersion()).isEqualTo(CatalogProjection.VERSION);

        assertThat(item.isConfigured()).isFalse();

        ProductSnapshot nextSnapshot = new ProductSnapshot(
                "00010001",
                "product 1",
                "desc",
                9.99,
                Map.of(
                        "category", "category-1"
                )
        );

        when(categoryService.findPath(anyString()))
                .thenReturn(
                        List.of(
                                "unconfigured_categories", "category-1"
                        )
                );

        item = catalogService.applyProductSnapshotToItem(item, nextSnapshot);

        System.out.println(item.getCategoryPath());

        assertThat(item.isConfigured()).isTrue();
        assertThat(item.getCategoryPath()).containsExactly(
                "unconfigured_categories", "category-1"
        );
    }

    @Test
    void updateItem_product_success() {
        CatalogItem item = configuredItem();
        assertThat(item.getPrice()).isEqualTo(9.99);
        assertThat(item.getCategoryPath()).containsExactly(
                "category-parent-1", "category-1"
        );

        ProductSnapshot snapshot = new ProductSnapshot(
                "00010001",
                "product 1",
                "desc",
                19.99,
                Map.of(
                        "category", "category-2"
                )
        );

        when(categoryService.findPath("category-2"))
                .thenReturn(List.of(
                        "unconfigured_categories", "category-2"
                ));

        catalogService.applyProductSnapshotToItem(item, snapshot);

        assertThat(item.getPrice()).isEqualTo(19.99);
        assertThat(item.getCategoryId()).isEqualTo("category-2");
        assertThat(item.getCategoryPath()).containsExactly(
                "unconfigured_categories", "category-2"
        );
    }

    @Test
    void updateItem_inventory_success() {
        CatalogItem item = configuredItem();
        assertThat(item.getAvailableQuantity()).isEqualTo(5);
        assertThat(item.getReservedQuantity()).isEqualTo(6);

        InventorySnapshot snapshot = new InventorySnapshot(
                "00010001",
                4,
                7,
                "aisle 1",
                Instant.now()
        );

        catalogService.applyInventorySnapshotToItem(item, snapshot);

        assertThat(item.getAvailableQuantity()).isEqualTo(4);
        assertThat(item.getReservedQuantity()).isEqualTo(7);
    }

    @Test
    void activateItem_success() {
        CatalogItem item = configuredItem();
        boolean activated = item.activate(
                StatusDetails.builder()
                        .message(StatusDetails.AVAILABLE)
                        .build()
        );

        assertThat(activated).isTrue();
        assertThat(item.getStatus().getStatus()).isEqualTo(ActiveStatus.ACTIVE);
        assertThat(item.getStatus().getReason()).isEqualTo(StatusReason.IN_STOCK);
        assertThat(item.getStatus().getDetails().getMessage()).isEqualTo(StatusDetails.AVAILABLE);
    }

    @Test
    void activate_item_failure() {
        CatalogItem item = notSellableItem();
        boolean activated = item.activate(
                StatusDetails.builder()
                        .message(StatusDetails.AVAILABLE)
                        .build()
        );

        assertThat(activated).isFalse();
        assertThat(item.getStatus().getStatus()).isEqualTo(ActiveStatus.INACTIVE);
    }
}
