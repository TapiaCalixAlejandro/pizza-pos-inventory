package com.msvc.inventory.repository;

import com.msvc.inventory.entity.InventoryMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {
    Page<InventoryMovement> findByIngredient_IdOrderByCreatedAtDesc(
            Long ingredientId,
            Pageable pageable
    );

    Page<InventoryMovement> findByOrderIdOrderByCreatedAtDesc(
            Long orderId,
            Pageable pageable
    );

    Page<InventoryMovement> findByReservationIdOrderByCreatedAtDesc(
            Long reservationId,
            Pageable pageable
    );

    boolean existsByIngredient_Id(Long ingredientId);
}
