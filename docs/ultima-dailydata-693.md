# DailyAttend_2026_06 (opcode 693 / 0x02B5) — decode and writer

Status: writer in `UltimaRewardTable` (`src/main/java/net/swordie/ms/client/character/ultima/`), sent from
`UltimaEvent.sync` (login / channel entry). Evidence: GMS captures `gms-1122-ultima-272` (2026-11-22) and
`gms-1123-ultima-checkin` (2026-11-23), both channel captures.

## 1. Why the reward slots are empty without it

The two windows do not draw the `itemID` written in their own client data. They resolve each slot by **path**:

| Window | Client binding (`UI.wz/UIWindowEvent3.img`) |
|---|---|
| 1795 Supply Report | `itemslot:1..60` -> `itemIDRtPath = "DailyAttend_2026_06/item/<n>/id"`, most also `itemCountRtPath = ".../item/<n>/count"` |
| 1797 Ultima Archive | `itemslot:1..6` -> `itemIDRtPath = "DailyAttend_2026_06/item2/<k>/id"` |

(there is no `itemslot` under 1796; it draws skills only).

The 2026-11-23 capture names the same tree in an NPC notice sent 0.35 s after the table
(`0x02A0 NPC_NOTICE`, 21:45:22.678):

```
Daily Supply Guide | Today's Supply: #irt{DailyAttend_2026_06/item/#R600525Exday#/id}  Check the Supply Report.
```

So the client needs a tree rooted at `DailyAttend_2026_06` with `item/<n>/{id,count}` and `item2/<k>/id`.
That tree is opcode 693, 38,708 bytes, byte-identical in all three occurrences (two characters, two dates) and in the
15 v272 logins already on record — event content, not character state.

## 2. When GMS sends it

Once per channel entry, inside the burst of static content tables; never on opening a window.

| Capture | Channel entry | Burst | 693 |
|---|---|---|---|
| 1122 21:42 | 21:42:23.914 (first packet) | 0x024D, 0x024E, 0x0250 (39,912 B), 0x0265, 0x0260, 0x027D, 0x0269, 0x0181, 0x027F, 0x02A4, 0x02B0 | 21:42:30.540 |
| 1122 21:57 (channel change) | 21:57:22.315 | the same set | 21:57:45.512 |
| 1123 21:44 | 21:44:20.687 | 0x024D..0x02B0 21:44:56–21:45:07 | 21:45:22.330 |

The windows were opened later (21:47:01, 21:49:20 in the 1122 capture) with no 693 around them.

## 3. Wire format

A chart parse of the whole packet consumes exactly 38,708 bytes:

```
packet  := section*
section := int32 id, node
node    := int32 n1, n1 × (str name, int32 value)     // first int group
           int32 n2, n2 × (str name, int32 value)     // second int group
           int32 n3, n3 × (str name, str value)
           int32 n4, n4 × (str name, node)
str     := uint16 byteLength, bytes
```

The number of groups is fixed at four; their sizes vary per node, which is why the same bytes read as a tree and not
as a flat list. `n1` is the group GMS uses for every reward field.

### Sections

| Offset | id | Content |
|---|---|---|
| `0x000` | 3 | `u32 0`; `n2 = 6` quest ids (`mapQuestID` 600306, `missionInfoQuestID` 600304, `monsterQuestID` 600312, `playerInfoQuestID` 600307, `rewardInfoQuestID` 600305, `spDiceQuestID` 600308); `n4 = 3` tables: `spDice` (6 dice faces, each `add`/`mul`), `tileData` (`type` -> `1` -> `FertBonus` 400…), `validDate` (`endTime` `20270213000000`). Ends `0x211`. |
| `0x211` | 3 | `n4 = 3`: **`item`** (62 rows keyed `"1".."62"`, lexicographic order `1,10,11,…,19,2,20,…`), **`item2`** (6 rows keyed `"1".."6"`), `validDate` (`endTime` `20270210020000`). Ends `0x1713`. |
| `0x1713` | 4 | `n4 = 4`: `Config` (17 tuning ints: `clearTimeFactor` 50, `defReduceCoef` 100, `reviveGaugeSec` 10, …), `Hero` (looks at levels 0/15/30: `gender` plus 14 equipment slots, and the 180-level stat table with `atk`, `cri`, `def`, `expToNext`, `hpRegen`, `matk`, `maxHp`, `moveSpeed`, `atkSpeed`, `criDamR`), `Utility` (`DropRate`, `GoldRate`, `InventorySlot`, `OfflineTime`, `SkillSlot`, `info`->`questID` 600605), `validDate` (`endTime` `20991231235959`). Ends `0x9734` = end of packet. |

No Training Report data is in the packet: 1796 has no itemslots. `item2` is not the Archive's WZ `itemID` list
(2637168, 2632290, …); its six ids are 2832303, 3019832, 2832304, 2832305, 2832307, 2832308 — the server table is what
the client shows.

### One reward row (GMS `item/1`, capture `0x23B`)

| Offset | Bytes | Meaning |
|---|---|---|
| `0x23B` | `01 00 31` | name `"1"` |
| `0x23E` | `03 00 00 00` | `n1 = 3` |
| `0x242` | `05 00 "count" 01 00 00 00` | count 1 |
| `0x24D` | `02 00 "id" E7 2F 25 00` | item 2437095 |
| `0x255` | `05 00 "inven" 02 00 00 00` | USE tab |
| `0x25D` | `00 00 00 00` | `n2 = 0` |
| `0x261` | `01 00 00 00` | `n3 = 1` |
| `0x265` | `0A 00 "expireDate" 0E 00 "20270210020000"` | expiry |
| `0x285` | `00 00 00 00` | `n4 = 0` |

Rows 1..5 and 50 of the capture carry the same item and count as the old WZ-derived table; every other ladder row
changed (section 4).

## 4. What the writer emits

`UltimaRewardTable.table()` writes section 2 only:

* `item/<level>/{count,id,inven,expireDate}` for the 60 rows of `ultima-supplies-272.tsv`;
* `item2/<tier>/{count,id,inven[,expireDate]}` for the 6 rows of `ultima-archive-272.tsv`;
* `validDate/endTime` = the reward expiry.

Both tables are now the **capture's** rows, not the client's placeholder itemslot itemIDs: read from
`gms-1123-ultima-checkin/2026-11-23 2144 Channel 1.txt`, opcode 693 at 21:45:22.330, `item` at `0x225..0x1516` and
`item2` at `0x1516..0x1713` (byte-identical in the 2026-11-22 capture). Values come from the same tables the claims pay
out from, so the icon and the grant cannot disagree.

Where the two sources differ (old WZ-derived -> captured):

* Supplies: levels 1-5 and 50 are unchanged. Levels 6-49 and 51-60 change item id, and levels 6, 8, 11, 13, 14, 16,
  18, 19, 21, 23, 24, 26, 29, 31, 33, 35, 37, 39, 41, 43, 47, 52, 53, 54, 57, 59 and 60 also change count (27 rows).
  Notably level 6 becomes 2831743 x50 (was 2637168 x10), levels 47/52/57 become 2638500 x2000, level 54 becomes 2710054
  x20 and level 60 becomes 2710054 x20 (was 2831239 x1). Every supplies row keeps `inven 2` and the `20270210020000`
  expiry in both sources.
* Archive: all six ids change (2637168/2632290/2831743/2638457/2637656/2637656 -> 2832303/3019832/2832304/2832305/2832307/
  2832308), the counts stay 1. Tier 2 is the one row where the envelope differs between the two sources as well: GMS
  carries `inven 3` (SETUP) and no `expireDate`, where the old table implied USE + expiry.

The captured table has two further `item` rows that no ladder step reaches (the window has 60 slots): key 61 =
2831239 x1 and key 62 = 2049793 x1, both USE with the same expiry. They are not in `ultima-supplies-272.tsv`; the
golden test adds them so the captured section can be rebuilt exactly.

GMS writes each map's keys in string order (`1, 10, 11, …, 19, 2, 20, …`); the writer sorts the same way, so the
emitted bytes line up with the capture.

Golden tests: `UltimaRewardTableGoldenTest` rebuilds the whole captured reward section (all 62 `item` rows, the 6
`item2` rows and `validDate`, 5,378 bytes stored in `src/test/resources/ultima/dailydata-693-reward-section.hex`) and
compares it byte for byte with the capture; `UltimaRewardTableTest` reads the shipped packet back and checks every row
(id, count, inven, expiry) against the two data tables.

## 5. Open points

1. Whether the client tolerates a section with only the reward tables is not proven in game; it resolves by path, and it
   survives no table at all today, so a partial tree is the low-risk step. A full-tree writer would also need the dice,
   hero and config content, which is not in our data files.
2. The shipped packet has 60 `item` rows, the capture 62 (see above). The extra two are reported, not sent.
