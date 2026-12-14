package com.msvc.inventory.controller;

import com.msvc.inventory.dto.request.InventoryMovementRequest;
import com.msvc.inventory.dto.response.InventoryMovementResponse;
import com.msvc.inventory.service.InventoryMovementService;
import com.msvc.inventory.shared.constants.InventoryMovementMessages;
import com.msvc.inventory.shared.responses.ApiResponse;
import com.msvc.inventory.shared.responses.ResponseFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api")
@Tag(
        name = "Inventory movements",
        description = "Operations related to ingredient stock movements."
)
public class InventoryMovementController {
    private final ResponseFactory responseFactory;
    private final InventoryMovementService movementService;

    public InventoryMovementController(
            ResponseFactory responseFactory,
            InventoryMovementService movementService
    ) {
        this.responseFactory = responseFactory;
        this.movementService = movementService;
    }

    @Operation(
            summary = "Register a stock movement",
            description = """
                    Registers an entry, exit or adjustment for the given ingredient and updates its current stock.
                    Exit movements are rejected if they would bring current stock below the reserved stock.
                    Movements on inactive ingredients are rejected.
                    """
    )
    @ApiResponses(
            {
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "201",
                            description = "Movement registered successfully."
                    ),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "400",
                            description = "Validation error, inactive ingredient, or insufficient available stock."
                    ),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "404",
                            description = "Ingredient not found."
                    )
            }
    )
    @PostMapping("/inventories/{ingredientId}/movements")
    public ResponseEntity<ApiResponse<InventoryMovementResponse>> registerMovement(
            @Parameter(description = "Ingredient identifier", example = "1")
            @PathVariable @Positive Long ingredientId,
            @Valid @RequestBody InventoryMovementRequest request
    ) {
        InventoryMovementResponse response = movementService.register(ingredientId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        responseFactory
                                .success(
                                        InventoryMovementMessages.INVENTORY_MOVEMENT_REGISTERED,
                                        response
                                )
                );
    }

    @Operation(
            summary = "List movements of an ingredient",
            description = "Returns a paginated list of stock movements for the given ingredient, newest first."
    )
    @ApiResponses(
            {
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "200",
                            description = "Movements retrieved successfully."
                    ),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "400",
                            description = "Invalid pagination parameters."
                    ),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "404",
                            description = "Ingredient not found."
                    )
            }
    )
    @GetMapping("/inventories/{ingredientId}/movements")
    public ResponseEntity<ApiResponse<Page<InventoryMovementResponse>>> getByIngredient(
            @Parameter(description = "Ingredient identifier", example = "22")
            @PathVariable @Positive Long ingredientId,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Page must be zero or greater.")
            int page,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "Page size must be at least 1.")
            @Max(value = 100, message = "Page size must not exceed 100.")
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<InventoryMovementResponse> movements = movementService.findByIngredient(ingredientId, pageable);

        return ResponseEntity
                .ok(
                        responseFactory
                                .success(
                                        InventoryMovementMessages.INVENTORY_MOVEMENT_RETRIEVED,
                                        movements
                                )
                );
    }

    @Operation(
            summary = "List movements of an order",
            description = "Returns a paginated list of stock movements generated by the given order."
    )
    @GetMapping("/movements/order/{orderId}")
    public ResponseEntity<ApiResponse<Page<InventoryMovementResponse>>> getByOrder(
            @Parameter(description = "Order identifier", example = "42")
            @PathVariable @Positive Long orderId,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Page must be zero or greater.")
            int page,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "Page size must be at least 1.")
            @Max(value = 100, message = "Page size must not exceed 100.")
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<InventoryMovementResponse> movements = movementService.findByOrder(orderId, pageable);

        return ResponseEntity
                .ok(
                        responseFactory
                                .success(
                                        InventoryMovementMessages.INVENTORY_MOVEMENT_RETRIEVED,
                                        movements
                                )
                );
    }

    @Operation(
            summary = "List movements of a reservation",
            description = "Returns a paginated list of stock movements linked to the given reservation."
    )
    @GetMapping("/movements/reservation/{reservationId}")
    public ResponseEntity<ApiResponse<Page<InventoryMovementResponse>>> getByReservation(
            @Parameter(description = "Reservation identifier", example = "7")
            @PathVariable @Positive Long reservationId,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Page must be zero or greater.")
            int page,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "Page size must be at least 1.")
            @Max(value = 100, message = "Page size must not exceed 100.")
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<InventoryMovementResponse> movements = movementService.findByReservation(reservationId, pageable);

        return ResponseEntity
                .ok(
                        responseFactory
                                .success(
                                        InventoryMovementMessages.INVENTORY_MOVEMENT_RETRIEVED,
                                        movements
                                )
                );
    }
}
