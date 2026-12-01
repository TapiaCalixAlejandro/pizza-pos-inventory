-- ====================================
-- V2: Harden inventory constraint
-- ====================================

-- 1.- Preserve recipe references to inventory ingredients
ALTER TABLE recipe_ingredients
    DROP CONSTRAINT fk_recipe_ingredients_inventory;

ALTER TABLE recipe_ingredients
    ADD CONSTRAINT fk_recipe_ingredients_inventory
    FOREIGN KEY (ingredient_id)
    REFERENCES inventories (id)
    ON DELETE RESTRICT;

-- 2.- Preserve inventory movement history
ALTER TABLE inventory_movements
    DROP CONSTRAINT fk_inventory_movements_inventory;

ALTER TABLE inventory_movements
    ADD CONSTRAINT
    fk_inventory_movements_inventory
    FOREIGN KEY (ingredient_id)
    REFERENCES inventories (id)
    ON DELETE RESTRICT;

-- 3.- Preserve movement references to reservations
ALTER TABLE inventory_movements
    DROP CONSTRAINT fk_inventory_movements_reservation;

ALTER TABLE inventory_movements
    ADD CONSTRAINT fk_inventory_movements_reservation
    FOREIGN KEY (reservation_id)
    REFERENCES inventory_reservations (id)
    ON DELETE RESTRICT;

-- 4.- Case-insensitive uniqueness on inventory name
ALTER TABLE inventories
    DROP CONSTRAINT uk_inventory_name;

CREATE UNIQUE INDEX uk_inventory_name_lower
    ON inventories (LOWER(name));