package com.msvc.inventory.service.impl;

import com.msvc.inventory.dto.request.InventoryMovementRequest;
import com.msvc.inventory.dto.response.InventoryMovementResponse;
import com.msvc.inventory.entity.Inventory;
import com.msvc.inventory.entity.InventoryMovement;
import com.msvc.inventory.enums.IngredientStatus;
import com.msvc.inventory.enums.MovementType;
import com.msvc.inventory.mapper.InventoryMovementMapper;
import com.msvc.inventory.repository.InventoryMovementRepository;
import com.msvc.inventory.repository.InventoryRepository;
import com.msvc.inventory.service.InventoryMovementService;
import com.msvc.inventory.shared.constants.InventoryMessages;
import com.msvc.inventory.shared.constants.InventoryMovementMessages;
import com.msvc.inventory.shared.exception.BusinessException;
import com.msvc.inventory.shared.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;

@Service
public class InventoryMovementServiceImpl implements InventoryMovementService {
    private static final Logger LOGGER = LoggerFactory.getLogger(InventoryMovementServiceImpl.class);

    private static final Set<MovementType> MANUAL_ALLOWED = Set.of(
        MovementType.PURCHASE,
        MovementType.ADJUSTMENT_IN,
        MovementType.ADJUSTMENT_OUT,
        MovementType.WASTE
        // RETURN_FROM_CUSTOMER y RETURN_TO_SUPPLIER: pendientes
        // de un flujo que reciba orderId/referenceId de origen
    );

    private final InventoryMovementMapper movementMapper;
    private final InventoryRepository inventoryRepository;
    private final InventoryMovementRepository movementRepository;

    public InventoryMovementServiceImpl(
            InventoryMovementMapper movementMapper,
            InventoryRepository inventoryRepository,
            InventoryMovementRepository movementRepository
    ) {
        this.movementMapper = movementMapper;
        this.inventoryRepository = inventoryRepository;
        this.movementRepository = movementRepository;
    }

    @Transactional
    @Override
    public InventoryMovementResponse register(Long ingredientId, InventoryMovementRequest request) {
        if (request == null) {
            throw new BusinessException("Movement request is required.");
        }

        if (request.getType() == null) {
            throw new BusinessException("Movement type is required.");
        }

        if (request.getQuantity() == null || request.getQuantity().signum() <= 0) {
            throw new BusinessException("Quantity must be greater than zero.");
        }

        if (!MANUAL_ALLOWED.contains(request.getType())) {
            throw new BusinessException(
                    "Movement type " + request.getType() +
                    " must be registered by the orders/reservations flow."
            );
        }

        LOGGER.info(
                "Register inventory movement [ingredientId={}, type={}]",
                ingredientId,
                request.getType()
        );

        // LOCK: serializa operaciones sobre este ingrediente
        Inventory inventory = inventoryRepository
                .findByIdForUpdate(ingredientId)
                .orElseThrow(() -> new ResourceNotFoundException(InventoryMessages.INVENTORY_INGREDIENT_NOT_FOUND));

        // Rechazar movimientos sobre ingrediente INACTIVE
        if (inventory.getStatus() == IngredientStatus.INACTIVE) {
            throw new BusinessException(InventoryMovementMessages.INVENTORY_MOVEMENT_INACTIVE_INGREDIENT);
        }

        // Calcular nuevo stock segun direccion del tipo
        BigDecimal previousStock = inventory.getCurrentStock();
        BigDecimal newStock;

        if (request.getType().isExit()) {
            newStock = previousStock.subtract(request.getQuantity());

            // INVARIANTE: no bajar de reservedStock
            if (newStock.compareTo(inventory.getReservedStock()) < 0) {
                throw new BusinessException(
                    String.format(
                        "%s Available: %s",
                        InventoryMovementMessages.INVENTORY_MOVEMENT_INSUFFICIENT_STOCK,
                        inventory.getAvailableStock()
                    )
                );
            }
        } else {
            newStock = previousStock.add(request.getQuantity());
        }

        // Actualizar el stock en la entidad gestionada
        inventory.setCurrentStock(newStock);
        // El dirty-checking de Hibernate hará el UPDATE al commiter

        // Normalizar description
        String desc = request.getDescription() == null ? null : request.getDescription().trim();
        if (desc != null && desc.isEmpty()) desc = null;

        // Crear el movimiento (historial inmutable)
        InventoryMovement movement = movementMapper.toEntity(request);
        movement.setIngredient(inventory);
        movement.setPreviousStock(previousStock);
        movement.setNewStock(newStock);
        movement.setDescription(desc);

        // TODO: set createdBy from SecurityContext once authentication is wired
        // movement.setCreatedBy(currentUserId());

        InventoryMovement saved = movementRepository.saveAndFlush(movement);

        LOGGER.info(
                "Movement registered [id={}, type={}, ingredientId={}, previous={}, new={}]",
                saved.getId(),
                saved.getType(),
                inventory.getId(),
                previousStock,
                newStock
        );

        return movementMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<InventoryMovementResponse> findByIngredient(Long ingredientId, Pageable pageable) {
        if (!inventoryRepository.existsById(ingredientId)) {
            throw new ResourceNotFoundException(InventoryMessages.INVENTORY_INGREDIENT_NOT_FOUND);
        }

        return movementRepository
                .findByIngredient_IdOrderByCreatedAtDesc(ingredientId, pageable)
                .map(movementMapper::toResponse);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<InventoryMovementResponse> findByOrder(Long orderId, Pageable pageable) {
        return movementRepository
                .findByOrderIdOrderByCreatedAtDesc(orderId, pageable)
                .map(movementMapper::toResponse);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<InventoryMovementResponse> findByReservation(Long reservationId, Pageable pageable) {
        return movementRepository
                .findByReservationIdOrderByCreatedAtDesc(reservationId, pageable)
                .map(movementMapper::toResponse);
    }
}
