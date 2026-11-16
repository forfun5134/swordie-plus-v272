-- V251 only removed the global Spell Trace row at chance 500; a database whose row was set to another chance still has it.
DELETE FROM mob_drops WHERE mobid = -1 AND itemid = 4001832;
