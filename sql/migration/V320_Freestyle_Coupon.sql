-- Freestyle Coupon (5503000): the equip is worn by either gender and shows [Unisex] after its name
ALTER TABLE items
  ADD COLUMN unisex BOOLEAN NOT NULL DEFAULT 0;
