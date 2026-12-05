package com.warehouse.mapper;

import com.warehouse.dto.response.InboundOrderResponse;
import com.warehouse.entity.InboundItem;
import com.warehouse.entity.InboundOrder;
import com.warehouse.entity.Location;
import com.warehouse.entity.Product;
import com.warehouse.entity.Supplier;
import com.warehouse.entity.enums.ItemCondition;
import java.math.BigDecimal;
import java.util.List;

public interface InboundOrderMapper {
    static InboundOrderResponse toResponse(InboundOrder order, List<InboundItem> items) {
        Supplier supplier = order.getSupplier();
        return new InboundOrderResponse(order.getId(), order.getOrderNo(), supplier.getId(), order.getStatus(),
                order.getExpectedAt(), items.stream().map(InboundOrderMapper::line).toList(),
                order.getCreatedBy().getUsername(), order.getCreatedAt(), supplier.getName());
    }

    private static InboundOrderResponse.Line line(InboundItem item) {
        Product product = item.getProduct();
        Location location = item.getLocation();
        BigDecimal received = item.getQtyReceived() == null ? BigDecimal.ZERO : item.getQtyReceived();
        BigDecimal accepted = item.getItemCondition() == null || item.getItemCondition() == ItemCondition.GOOD
                ? received : BigDecimal.ZERO;
        return new InboundOrderResponse.Line(item.getId(), product.getId(), item.getBatch() == null ? null : item.getBatch().getId(),
                location == null ? null : location.getId(), item.getQtyOrdered(), received, item.getUnitCost(),
                accepted, received.subtract(accepted),
                item.getQtyOrdered().subtract(received).max(BigDecimal.ZERO), item.getProposedBatchNo(),
                location == null ? null : location.getCode(), item.getMfgDate(), item.getExpiryDate(), item.getItemCondition(),
                item.getNote(), product.getSkuCode(), product.getName(), product.getCategory(), product.isPerishable(),
                product.getStorageCondition(), product.isHasExpiry());
    }
}
