-- Shop prices are meso amounts the client reads as an int64 (SHOP_OPEN row: encodeLong(price)), and the
-- v272 Operation Ultima shops price a Plasma Heart at 3,000,000,000 mesos, past the int range.
ALTER TABLE shopitems MODIFY price bigint DEFAULT NULL;
