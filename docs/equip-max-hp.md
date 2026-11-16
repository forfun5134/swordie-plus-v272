# Max HP from equips: item % and hammer stats

Found on a level 300 Phantom whose potions stopped at 89,877 HP while the stat window showed 110,688. Max MP was off
too (59,471 against 75,551). Two separate bugs; the numbers below are from that character.

## Item Max HP / MP % (server too low)

Some equips have their own Max HP or MP %, in Character.wz `info/incMHPr` and `info/incMMPr`: Source of Suffering
(1122430) and 1122447 have `incMHPr = 5` each. The equip loader read `incMHP` / `incMMP` but not these, so the server
lost the 10%. They now load into `EquipItemInfo` (ItemData dat part version 16) and count in `Equip.getBaseStat` for
`mhpR` / `mmpR`.

## Exceptional hammer stats (client too high)

The equip packet (`Equip.encode`) sends the stat totals and then the exceptional enhancement part in its own block.
The client adds that block on top of the totals, so the totals have to leave it out (`getTotalStatWithoutExceptional`).
They didn't, and the stat window counted every hammer stat twice: 8,000 Max HP and 8,000 Max MP too much for the
face, eye, earrings, medal and belt. The Star Force part, also sent on its own afterwards, is part of the totals (the
client doesn't add it again). The server's own stats (`getTotalStat`) count the hammer once, as before.

## How the numbers fit

Max HP = (AP + Union grid + passives + equips) x (1 + Max HP %) + Union members. With the two fixes the server gives
(43,305) x 2.06 + 5,000 = 94,208 for that Phantom with Hyper Body, and the client shows the same.

Test: `EquipExceptionalStatsTest`.
