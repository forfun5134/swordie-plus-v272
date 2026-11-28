-- Zero's Beta links: the client keeps them 14 bits an outfit page in 8 bytes (the worn outfit, then the three cash
-- preset pages), so the column holds the whole mask.
ALTER TABLE zeroinfo MODIFY COLUMN dbcharzerolinkcashpart BIGINT DEFAULT '0';
