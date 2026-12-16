package com.warehouse.service.impl;

import com.warehouse.entity.Batch;
import com.warehouse.entity.Location;
import com.warehouse.entity.Product;
import com.warehouse.repository.InventoryRepository;
import java.math.BigDecimal;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import static com.warehouse.util.WarehouseRules.*;

@Component
@RequiredArgsConstructor
class StorageRules {
    private static final Set<String> CONDITIONS = Set.of("AMBIENT", "COLD", "FROZEN", "HAZARDOUS");
    private final InventoryRepository inventory;

    String profileCode(String input) {
        if (optional(input) == null) {
            return null;
        }
        String profile = code(input, "storageCondition");
        require(profile.length() <= 30, "storageCondition", "Điều kiện bảo quản dài tối đa 30 ký tự");
        require(CONDITIONS.contains(profile), "storageCondition", "Chọn AMBIENT, COLD, FROZEN hoặc HAZARDOUS");
        return profile;
    }

    String condition(Batch batch) {
        return batch.getStorageCondition() == null ? batch.getProduct().getStorageCondition() : batch.getStorageCondition();
    }

    boolean accepts(Product product, String requiredProfile, Location location, boolean quarantine) {
        if (!location.isActive() || location.isLocked() || quarantine || location.isQuarantine()) {
            return false;
        }
        if (requiredProfile != null && !requiredProfile.equals(location.getStorageCondition())) {
            return false;
        }
        if (requiredProfile == null && product.getIsolationGroup() == null) {
            return true;
        }
        return inventory.findByLocationWarehouseNameAndLocationZoneNameAndQtyOnHandGreaterThan(
                        location.getWarehouseName(), location.getZoneName(), BigDecimal.ZERO).stream()
                .allMatch(row -> compatible(product, requiredProfile, row.getBatch()));
    }

    boolean compatible(Product incoming, String profile, Batch existing) {
        // accepts() kiểm tra điều kiện của ô. Hiện chưa có quy tắc loại trừ giữa các lô cùng khu.
        return true;
    }
}
