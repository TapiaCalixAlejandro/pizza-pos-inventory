package com.msvc.inventory.service.impl;

import com.msvc.inventory.dto.request.InventoryRequest;
import com.msvc.inventory.dto.response.InventoryResponse;
import com.msvc.inventory.entity.Inventory;
import com.msvc.inventory.enums.IngredientStatus;
import com.msvc.inventory.mapper.InventoryMapper;
import com.msvc.inventory.repository.InventoryMovementRepository;
import com.msvc.inventory.repository.InventoryRepository;
import com.msvc.inventory.repository.InventoryReservationDetailRepository;
import com.msvc.inventory.repository.RecipeIngredientRepository;
import com.msvc.inventory.service.InventoryService;
import com.msvc.inventory.shared.constants.InventoryMessages;
import com.msvc.inventory.shared.exception.BusinessException;
import com.msvc.inventory.shared.exception.DuplicateResourceException;
import com.msvc.inventory.shared.exception.ResourceNotFoundException;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class InventoryServiceImpl implements InventoryService {
    private static final Logger LOGGER = LoggerFactory.getLogger(InventoryServiceImpl.class);

    private final InventoryMapper inventoryMapper;
    private final InventoryRepository inventoryRepository;
    private final InventoryMovementRepository movementRepository;
    private final RecipeIngredientRepository recipeIngredientRepository;
    private final InventoryReservationDetailRepository reservationDetailRepository;

    public InventoryServiceImpl(
            InventoryMapper inventoryMapper,
            InventoryRepository inventoryRepository,
            InventoryMovementRepository movementRepository,
            RecipeIngredientRepository recipeIngredientRepository,
            InventoryReservationDetailRepository reservationDetailRepository
    ) {
        this.inventoryMapper = inventoryMapper;
        this.inventoryRepository = inventoryRepository;
        this.movementRepository = movementRepository;
        this.recipeIngredientRepository = recipeIngredientRepository;
        this.reservationDetailRepository = reservationDetailRepository;
    }

    @Transactional
    @Override
    public InventoryResponse create(InventoryRequest request) {
        LOGGER.info(
                "Adding ingredient to the inventory [name={}, unit={}]",
                request.getName(),
                request.getUnit()
        );

        String normalizedName = request.getName().trim();

        if (inventoryRepository.existsByNameIgnoreCase(normalizedName)) {
            LOGGER.warn(
                    "Ingredient already exists [name={}].",
                    request.getName()
            );
            throw new DuplicateResourceException(InventoryMessages.INVENTORY_INGREDIENT_ALREADY_EXISTS);
        }

        Inventory inventory = inventoryMapper.toEntity(request);
        inventory.setName(normalizedName);
        inventory.setCurrentStock(BigDecimal.ZERO);
        inventory.setReservedStock(BigDecimal.ZERO);
        inventory.setStatus(IngredientStatus.ACTIVE);

        try {
            Inventory savedInventory = inventoryRepository.saveAndFlush(inventory);

            LOGGER.info(
                    "Inventory ingredient created successfully [id={}, name={}]",
                    savedInventory.getId(),
                    savedInventory.getName()
            );

            return inventoryMapper.toResponse(savedInventory);
        } catch (DataIntegrityViolationException exception) {
            String constraintName = getConstraintName(exception);

            // Conflicto de ingrediente inventario
            if ("uk_inventory_name_lower".equals(constraintName)) {
                throw new DuplicateResourceException(InventoryMessages.INVENTORY_INGREDIENT_ALREADY_EXISTS);
            }

            LOGGER.error(
                    "Database constraint violation while creating ingredient.",
                    exception
            );

            throw exception;
        }
    }

    @Transactional(readOnly = true)
    @Override
    public InventoryResponse findById(Long id) {
        LOGGER.info(
                "Getting ingredient inventory [id={}]",
                id
        );

        return inventoryRepository.findById(id)
                .map(inventoryMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(InventoryMessages.INVENTORY_INGREDIENT_NOT_FOUND));
    }

    @Transactional(readOnly = true)
    @Override
    public List<InventoryResponse> findAll() {
        LOGGER.info("Getting all ingredients inventory.");
        List<Inventory> inventories = inventoryRepository.findAll();

        return inventoryMapper.toResponseList(inventories);
    }

    @Transactional
    @Override
    public InventoryResponse update(Long id, InventoryRequest request) {
        LOGGER.info(
                "Updating ingredient inventory [id={}, name={}]",
                id,
                request.getName()
        );

        Inventory inventory = inventoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(InventoryMessages.INVENTORY_INGREDIENT_NOT_FOUND));

        String normalizedName = request.getName().trim();

        if (!inventory.getName().equalsIgnoreCase(normalizedName)
                && inventoryRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicateResourceException(InventoryMessages.INVENTORY_INGREDIENT_ALREADY_EXISTS);
        }

        // Cambio de unidad: bloquea si hay stock, reservas o historial
        boolean unitChanged = inventory.getUnit() != request.getUnit();

        if (unitChanged && (
                inventory.getCurrentStock().compareTo(BigDecimal.ZERO) > 0
                || inventory.getReservedStock().compareTo(BigDecimal.ZERO) > 0
                || movementRepository.existsByIngredient_Id(inventory.getId())
                || recipeIngredientRepository.existsByIngredient_Id(inventory.getId())
                || reservationDetailRepository.existsByIngredient_Id(inventory.getId()))) {
            throw new BusinessException(
                    "Cannot change the unit because the ingredient has existing " +
                    "inventory records, reservations or recipe references."
            );
        }

        try {
            inventory.setName(normalizedName);
            inventory.setUnit(request.getUnit());
            inventory.setMinimumStock(request.getMinimumStock());
            inventory.setCostPerUnit(request.getCostPerUnit());

            Inventory saved = inventoryRepository.saveAndFlush(inventory);

            LOGGER.info(
                    "Ingredient inventory update [id={}, name={}]",
                    saved.getId(),
                    saved.getName()
            );

            return inventoryMapper.toResponse(saved);
        } catch (DataIntegrityViolationException exception) {
            String constraintName = getConstraintName(exception);

            if ("uk_inventory_name_lower".equals(constraintName)) {
                throw new DuplicateResourceException(InventoryMessages.INVENTORY_INGREDIENT_ALREADY_EXISTS);
            }

            LOGGER.error(
                    "Database constraint violation while updating ingredient.",
                    exception
            );

            throw exception;
        }

    }

    @Transactional
    @Override
    public InventoryResponse updateStatus(Long id, IngredientStatus target) {
        LOGGER.info(
                "Updating status ingredient inventory [id={}]",
                id
        );

        if (target == null) {
            throw new BusinessException("Ingredient status is required.");
        }

        Inventory inventory = inventoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(InventoryMessages.INVENTORY_INGREDIENT_NOT_FOUND));

        if (inventory.getStatus() == target) {
            return inventoryMapper.toResponse(inventory);
        }

        if (target == IngredientStatus.INACTIVE
                && inventory.getReservedStock().compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException(
                    "Cannot deactivate an ingredient with active reservations."
            );
        }

        inventory.setStatus(target);
        Inventory saved = inventoryRepository.saveAndFlush(inventory);

        LOGGER.info(
                "Ingredient inventory updated successfully [id={} newStatus={}]",
                id,
                saved.getStatus()
        );

        return inventoryMapper.toResponse(saved);
    }

    private String getConstraintName(DataIntegrityViolationException exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violationException) {
                return violationException.getConstraintName();
            }

            cause = cause.getCause();
        }

        return null;
    }
}
