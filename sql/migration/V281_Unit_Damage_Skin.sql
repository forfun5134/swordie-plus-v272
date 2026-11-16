-- The unit damage skin each character applied from the damage skin window (item id, 0 = none) and when it was applied.
ALTER TABLE characterstats
ADD COLUMN unitdamageskinitem INT NOT NULL DEFAULT 0 AFTER createdtime,
ADD COLUMN unitdamageskintime DATETIME NULL DEFAULT NULL AFTER unitdamageskinitem;
