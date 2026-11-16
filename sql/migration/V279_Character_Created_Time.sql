-- When each character was made (the client gets it at channel entry; Send Package needs a character 3 days old).
-- Characters made before this column stay NULL and get no creation time.
ALTER TABLE characterstats
ADD COLUMN createdtime DATETIME NULL DEFAULT NULL AFTER lastlevelobtainedtime;
