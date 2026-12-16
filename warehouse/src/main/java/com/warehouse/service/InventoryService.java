package com.warehouse.service;

import com.warehouse.dto.request.InventoryRequest;
import com.warehouse.dto.response.InventoryResponse;
import java.util.List;

public interface InventoryService {
    InventoryResponse.Summary summarize(InventoryRequest.Search request);
    List<InventoryResponse> listInventory(InventoryRequest.Search request);

    InventoryResponse getInventory(Long id);
}
