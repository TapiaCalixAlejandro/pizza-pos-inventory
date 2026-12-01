package com.msvc.inventory.service;

import com.msvc.inventory.dto.request.InventoryRequest;
import com.msvc.inventory.dto.response.InventoryResponse;
import com.msvc.inventory.enums.IngredientStatus;

import java.util.List;

public interface InventoryService {

    InventoryResponse create(InventoryRequest request);

    InventoryResponse findById(Long id);

    List<InventoryResponse> findAll();

    InventoryResponse update(Long id, InventoryRequest request);

    InventoryResponse updateStatus(Long id, IngredientStatus target);

}
