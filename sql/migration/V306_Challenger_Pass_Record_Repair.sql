-- Challenger World: repair the test character's pass record after the 2026-11-20 14:29 session ended before its
-- quest record was saved. The 01:56 log shows the 500 coins in the ETC tab being converted into the point record
-- (the first write is point=500), then the 506035-506040 payouts (2,700) and, at 14:28, the 506017-506025 payouts
-- (3,200). The record was last saved at the 2,700 mark; the 3,200 and the later 300 (506042) were re-paid after the
-- restart only for the 300. Restore the 3,200 so the balance is the full 6,700 earned, and use up the already
-- converted coin items so the bag and the shop no longer show two balances.
UPDATE quests
SET qrvalue = 'score=900;point=6700', qrvalueex = 'score=900;point=6700'
WHERE questmanager_id = 6 AND qrkey = 600535 AND qrvalue = 'score=900;point=3500';

DELETE i
FROM items i
JOIN characters c ON c.etcinventory = i.inventoryid
WHERE c.id = 6 AND i.itemid = 4310386 AND i.quantity = 500;

-- The two support tracks were opened by the old free purchase path; leave their claimed rewards, but make the
-- Cash Shop passes buyable again (the CheckQuest records are completed by the server now).
UPDATE quests
SET qrvalue = REPLACE(qrvalue, 'active=1', 'active=0')
WHERE questmanager_id = 6 AND qrkey IN (506177, 506178);
