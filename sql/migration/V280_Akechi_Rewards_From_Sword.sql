-- Akechi Mitsuhide's rewards come from Mitsuhide's Sword (9601938) on the reward altar, not from Akechi (9601623).
DELETE FROM mob_drops WHERE mobid = 9601623 AND itemid IN (SELECT itemid FROM (SELECT itemid FROM mob_drops WHERE mobid = 9601938) AS sword);
UPDATE mob_drops SET mobid = 9601938 WHERE mobid = 9601623;
