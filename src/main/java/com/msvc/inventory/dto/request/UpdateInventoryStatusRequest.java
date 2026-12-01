package com.msvc.inventory.dto.request;

import com.msvc.inventory.enums.IngredientStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateInventoryStatusRequest(
        @NotNull(message = "Ingredient status is required.")
        IngredientStatus status
) { }
