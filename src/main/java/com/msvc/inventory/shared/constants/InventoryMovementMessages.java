package com.msvc.inventory.shared.constants;

public final class InventoryMovementMessages {
    private InventoryMovementMessages() {}

    public static final String INVENTORY_MOVEMENT_REGISTERED = "Stock movement registered successfully.";
    public static final String INVENTORY_MOVEMENT_RETRIEVED = "Stock movements retrieved successfully.";
    public static final String INVENTORY_MOVEMENT_INSUFFICIENT_STOCK = "Cannot reduce stock below reserved stock.";
    public static final String INVENTORY_MOVEMENT_INACTIVE_INGREDIENT = "Cannot register a movement for an inactive ingredient.";
}
