-- 67296 [Sia Astelle] Fallen Stars: the quest Sia Astelle's 2nd job (67297 Those Who Serve Providence) comes after.
-- It needs Alchiba Extinguished (4037382) and 30 Evil Eyes (2230100) killed (Quest.wz Check), but nothing gave the
-- item. The scene that starts it (field/enter_867172032.py, Shining Forest Path) has the Talking Tree say the Evil Eyes
-- of the forest took Alchiba, and sends you to the Giant Tree (101030000), whose only monster is the Evil Eye
-- (Map.wz life). Same format and chance as V115/V363/V364: quest items only drop for characters that have the quest.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2230100, 4037382, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2230100 AND itemid = 4037382);
