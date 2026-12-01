package com.msvc.inventory.controller;

import com.msvc.inventory.dto.request.InventoryRequest;
import com.msvc.inventory.dto.request.UpdateInventoryStatusRequest;
import com.msvc.inventory.dto.response.InventoryResponse;
import com.msvc.inventory.service.InventoryService;
import com.msvc.inventory.shared.constants.InventoryMessages;
import com.msvc.inventory.shared.responses.ApiResponse;
import com.msvc.inventory.shared.responses.ResponseFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/inventories")
@Tag(
        name = "Inventories",
        description = "Operations related to ingredient inventory management."
)
public class InventoryController {
    private final ResponseFactory responseFactory;
    private final InventoryService inventoryService;

    public InventoryController(
            ResponseFactory responseFactory,
            InventoryService inventoryService
    ) {
        this.responseFactory = responseFactory;
        this.inventoryService = inventoryService;
    }

    @Operation(
            summary = "Create an ingredient",
            description = "Creates a new ingredient inventory"
    )
    @ApiResponses(
            {
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "201",
                            description = "Inventory created successfully."
                    ),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "400",
                            description = "Validation error in the request body."
                    ),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "409",
                            description = "An ingredient with this name already exists."
                    )
            }
    )
    @PostMapping
    public ResponseEntity<ApiResponse<InventoryResponse>> create(
            @Valid @RequestBody InventoryRequest request
    ) {
        InventoryResponse response = inventoryService.create(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        responseFactory.success(
                                InventoryMessages.INVENTORY_INGREDIENT_CREATED,
                                response
                        )
                );
    }

    @Operation(
            summary = "Get all ingredients",
            description = "Returns a list of all ingredients in the inventory."
    )
    @ApiResponses(
            {
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "200",
                            description = "Ingredients retrieved successfully."
                    )
            }
    )
    @GetMapping
    public ResponseEntity<ApiResponse<List<InventoryResponse>>> getAll() {
        List<InventoryResponse> responses = inventoryService.findAll();

        return ResponseEntity
                .ok(
                        responseFactory.success(
                                InventoryMessages.INVENTORY_INGREDIENTS_RETRIEVED,
                                responses
                        )
                );
    }

    @Operation(
            summary = "Get an ingredient by its identifier",
            description = "Returns an ingredient by its identifier."
    )
    @ApiResponses(
            {
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "200",
                            description = "Ingredient retrieved successfully."
                    ),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "400",
                            description = "Invalid identifier (must be a positive number)."
                    ),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "404",
                            description = "Ingredient not found."
                    )
            }
    )
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<InventoryResponse>> getById(
            @Parameter(description = "Ingredient identifier", example = "1")
            @PathVariable @Positive Long id
    ) {
        InventoryResponse response = inventoryService.findById(id);

        return ResponseEntity
                .ok(
                        responseFactory.success(
                                InventoryMessages.INVENTORY_INGREDIENT_FOUND,
                                response
                        )
                );
    }

    @Operation(
            summary = "Update an ingredient",
            description = """
                    Updates an existing ingredient´s name, unit, minimum stock and cost per unit.
                    Changing the unit is rejected if the ingredient has stock, active reservations,
                    historical  movements or references in recipes.
                    """
    )
    @ApiResponses(
            {
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "200",
                            description = "Ingredient updated successfully."
                    ),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "400",
                            description = "Validation error, or the unit change is not all owed" +
                                    "due to existing stock, reservations, movements or recipe " +
                                    "references."
                    ),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "404",
                            description = "Ingredient not found."
                    ),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "409",
                            description = "An ingredient with this name already exists."
                    )
            }
    )
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<InventoryResponse>> update(
            @Parameter(description = "Ingredient identifier", example = "1")
            @PathVariable @Positive Long id,
            @Valid @RequestBody InventoryRequest request
    ) {
        InventoryResponse response = inventoryService.update(id, request);

        return ResponseEntity
                .ok(
                        responseFactory.success(
                                InventoryMessages.INVENTORY_INGREDIENT_UPDATED,
                                response
                        )
                );
    }

    @Operation(
            summary = "Update ingredient status",
            description = """
                    Activates or deactivates an existing ingredient.
                    Deactivation is rejected when the ingredient has activate reservations.
                    The operation is idempotent: applying the same status twice returns 200 without changes.
                    """
    )
    @ApiResponses(
            {
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "200",
                            description = "Status updated successfully (or already in the requested state)."
                    ),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "400",
                            description = "Validation error, or the ingredient cannot be deactivated while it " +
                                    "has active reservations."
                    ),
                    @io.swagger.v3.oas.annotations.responses.ApiResponse(
                            responseCode = "404",
                            description = "Ingredient not found."
                    )
            }
    )
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<InventoryResponse>> updateStatus(
            @Parameter(description = "Ingredient identifier", example = "1")
            @PathVariable @Positive Long id,
            @Valid @RequestBody UpdateInventoryStatusRequest request
    ) {
        InventoryResponse response = inventoryService.updateStatus(id, request.status());

        return ResponseEntity
                .ok(
                        responseFactory.success(
                                InventoryMessages.INVENTORY_INGREDIENT_STATUS_UPDATE,
                                response
                        )
                );
    }
}
