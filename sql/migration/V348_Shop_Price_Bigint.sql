-- Shop prices over 2,147,483,647 mesos: the server keeps a shop item's price as a long and the shop window takes it as
-- 8 bytes, but this column was an int, so a higher price couldn't be saved. Prices already saved stay as they are.
ALTER TABLE shopitems MODIFY price BIGINT NULL;
