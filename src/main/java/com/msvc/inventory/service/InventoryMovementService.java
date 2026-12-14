package com.msvc.inventory.service;

import com.msvc.inventory.dto.request.InventoryMovementRequest;
import com.msvc.inventory.dto.response.InventoryMovementResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface InventoryMovementService {
    InventoryMovementResponse register(Long ingredientId, InventoryMovementRequest request);
    Page<InventoryMovementResponse> findByIngredient(Long ingredientId, Pageable pageable);
    Page<InventoryMovementResponse> findByOrder(Long orderId, Pageable pageable);
    Page<InventoryMovementResponse> findByReservation(Long reservationId, Pageable pageable);
}
