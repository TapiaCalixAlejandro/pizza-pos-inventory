package com.msvc.inventory.enums;

public enum MovementType {
    PURCHASE(true),
    SALE(false),
    ADJUSTMENT_IN(true),
    ADJUSTMENT_OUT(false),
    WASTE(false),
    RETURN_FROM_CUSTOMER(true),     // <- entrada
    RETURN_TO_SUPPLIER(false);      // <- salida

    private final boolean entry;

    MovementType(boolean entry) {
        this.entry = entry;
    }

    public boolean isEntry() {
        return entry;
    }

    public boolean isExit() {
        return !entry;
    }
}
