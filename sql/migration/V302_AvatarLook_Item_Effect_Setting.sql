-- Decoration Inventory Effect Settings: the look's ten effect flags, bit i = flag i, all on by default
ALTER TABLE avatarlook ADD COLUMN effectsetting int NOT NULL DEFAULT 1023;
