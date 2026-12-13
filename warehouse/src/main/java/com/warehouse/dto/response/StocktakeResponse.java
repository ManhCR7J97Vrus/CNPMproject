package com.warehouse.dto.response;

import com.warehouse.entity.Stocktake;
import com.warehouse.entity.StocktakeLine;
import com.warehouse.entity.User;
import com.warehouse.entity.enums.StocktakeStatus;
import java.time.LocalDateTime;
import java.util.List;

public record StocktakeResponse(Long id, String referenceNo, StocktakeStatus status,
        Long locationId, String locationCode, String warehouseName,
        LocalDateTime snapshotAt, String createdBy, String countedBy, LocalDateTime countedAt,
        String reviewedBy, LocalDateTime reviewedAt, String reviewReason, List<Item> items) {

    public record Item(Long id, String skuCode, String batchNo, int expectedQty, int reservedQty,
                       Integer countedQty, Integer difference, String reason) {
        static Item from(StocktakeLine line) {
            Integer counted = line.getCountedQty();
            return new Item(line.getId(), line.getBatch().getProduct().getSkuCode(),
                    line.getBatch().getBatchNo(), line.getExpectedQty(), line.getReservedQty(),
                    counted, counted == null ? null : counted - line.getExpectedQty(), line.getReason());
        }
    }

    public static StocktakeResponse from(Stocktake sheet) {
        var location = sheet.getLocation();
        return new StocktakeResponse(sheet.getId(), sheet.getReferenceNo(), sheet.getStatus(),
                location.getId(), location.getCode(), location.getWarehouseName(),
                sheet.getSnapshotAt(), username(sheet.getCreatedBy()), username(sheet.getCountedBy()),
                sheet.getCountedAt(), username(sheet.getReviewedBy()), sheet.getReviewedAt(),
                sheet.getReviewReason(), sheet.getLines().stream().map(Item::from).toList());
    }

    private static String username(User user) {
        return user == null ? null : user.getUsername();
    }
}
