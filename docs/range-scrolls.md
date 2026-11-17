# Range scrolls and Chaos ranges

## Range scrolls (X, V, Premium, Miracle, Magical, ...)

These scrolls add a random Attack / Magic ATT (or stat) from a small range. Their Item.wz info (Consume/0204.img,
026x.img) has only `success` and sometimes a fixed bonus (for example `incSTR/DEX/INT/LUK` on the weapon X/V scrolls).
The range is only in the String.wz description, `Consume.img/<id>/autodesc` ("Attack Power +5 to +7"). The client does
not hold the range anywhere else: it sends the upgrade request and shows the item the server sends back. So the server
keeps the ranges in `resources/data/range-scrolls.tsv` (148 scrolls in v272.2), read by
`client/character/items/RangeScrolls.java`. A scroll's `chances` column gives its own odds.

| Scrolls | Range |
|---|---|
| X Armor / Accessory / Pet Equipment | 5-7 |
| X One-Handed / Two-Handed Weapon | 10-12 |
| V Armor / Accessory / Pet Equipment | 6-8 |
| V One-Handed / Two-Handed Weapon | 11-13 |
| Premium Accessory / Pet Equipment | 4-5 |
| Premium Weapon | 7-9 |
| Magical Weapon | 9-11 |
| Miracle Weapon | 2-5 |

Odds follow GMS: the lowest value 85%, then 10%, then 5% for three values, and 85% / 15% for two. Magical Weapon
scrolls (+9 to +11) have their own odds: 9 at 50%, 10 at 40%, 11 at 10%. Wider ranges (Heart Necklace Boost +3 to +7,
Miracle +2 to +5, ...) roll every value equally. Before the fix these scrolls used a slot and
added only their fixed bonus, or nothing.

Not covered: Yggdrasil scrolls (2048500-2048507) grow with the equipment's EXP (`level/info/<n>/inc*Min/Max`), a
different mechanic.

## Chaos Scrolls

The Enhance window shows the Incredible Chaos Scroll of Goodness (2049181, `incRandVol`) as stats 0~+6 and HP/MP
0~+60. The server rolled 0-10 for every stat. Now `INC_RAND_CHAOS_MAX = 6` (`RAND_CHAOS_MAX = 5` for the others), and
Max HP / Max MP get ten times the rolled amount (`ItemConstants.chaosStatScale`). Each amount is equally likely; the GMS
weights are not known.
