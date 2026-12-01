# Home Shopping and Collection - notes

GMS 272.3 packet capture (recording-shopping-01, 2026-11-22, server-to-client only): entering the Home, opening the
Shopping tab and starting the Small Mushroom House Furnishings Pack with Amy (Shopping 12).

## SetShoppingInfo (controller RPC 55, sent on RequestShoppingAndCollectionInfo)
Varint counts are zigzag (count * 2). Per pack: name (u16 length + UTF-16), category (zigzag length + ASCII), pack key
(same), duration in minutes (int), a byte (0), item count, item ids (int).

| Pack | Category / key | Minutes | Items |
|---|---|---|---|
| Small Mushroom House Furnishings Pack | Henesys / HenesysSmall | 360 | 2672063 2672064 2671051 2672067 2672068 2672065 2672066 2672055 2671004 2671005 2671006 2671040 2671039 2671044 2671049 |
| Large Mushroom House Furnishings Pack | Henesys / HenesysLarge | 540 | 2672017 2672061 2672062 2672022 2672023 2672024 2671007 2672060 2672004 2672000 2672001 2671000 2672058 2671003 2672169 2672172 |
| Small Old World Furnishings Pack | Ethnic / EthnicSmall | 360 | 2672040 2672039 2672044 2671017 2672043 2671018 2671052 2671045 2671047 2671048 2671043 |
| Large Old World Furnishings Pack | Ethnic / EthnicLarge | 540 | 2672037 2672038 2671015 2672010 2672041 2672042 2672059 2672011 2671009 2671016 |
| Small Period Furnishings Pack | Antique / AntiqueSmall | 360 | 2672030 2672031 2671010 2671014 2672008 2672009 2672036 2671011 2671012 2671013 2671041 2671042 2671046 2671050 |
| Large Period Furnishings Pack | Antique / AntiqueLarge | 540 | 2672028 2672029 2672007 2672032 2672035 2672006 2672033 2672005 2672034 2671010 2671038 2672170 2672173 |
| Small Townhouse Furnishings Pack | LithCafe / LithCafeSmall | 360 | 2672123 2672124 2672125 2672126 2672130 2672131 2672138 2671092 2671093 2671094 2671095 2671096 2671097 2671098 2631778 |
| Large Townhouse Furnishings Pack | LithCafe / LithCafeLarge | 540 | 2672122 2672127 2672128 2672129 2672132 2672133 2672134 2672135 2672121 2672139 2671091 2671114 2672171 2672174 |

## Starting a pack
1. SESSION_VALUE `LotteryName` = pack key (e.g. `HenesysSmall`).
2. The caretaker asks (SCRIPT_MESSAGE type 17, param 0x24, caretaker as speaker):
   `#face0#Shopping for the #b<pack name>#k will take #b6 hour(s)#k #r(4minute(s) additional reduction bonus)#k. Should I head out now?`
3. On yes, record 500778 is started and written in steps, ending as
   `bonusCoin=0;lotteryName=HenesysSmall;last=<start>;reward=2672064,Count:1;t=<end>` (times yy/MM/dd/HH/mm).
   The reward is rolled when shopping starts. `t` was start + 5 h 56 min: 6 h minus the 4-minute Shopping bonus.
   Trips take GMS's hours by default; the world setting home_shopping_time (percent of GMS's time, 1 to 100) shortens
   them, the bonus coming off first and the end rounded up to a whole minute, as the records keep minutes.
   With Amy at Shopping 10 the bonus was 4 minutes on the 6-hour Small pack and 6 on the 9-hour Large pack
   (capture gms-20261122-091333), Amy at 12 gave 6 on the Large pack, and Alvin at Shopping 9 gave none, with the red
   bonus text left out of the line (capture NisusWH-Alvin-01). So 2 minutes per 3 hours from Shopping 10:
   hours * 2 * (Shopping // 10) // 3 (inferred; Shopping 20 and up not seen). Record times are GMS's
   server clock (UTC there). `bonusCoin` is probably Decorating's extra reward.
4. The caretaker: `#face1#Okay! I'll pick out some nice furnishings, just you wait!`

## Collecting a finished trip (capture gms-20261122-091333; what triggers it isn't known yet)
1. INVENTORY_OPERATION adds the reward item (e.g. 2672064) to the Use inventory.
2. Record 500778 loses `t`, `lotteryName`, `bonusCoin` one step at a time, then the quest record is set to status 0,
   then the ex record becomes `last=<now>;reward=<item>,Count:1`.
3. The caretaker (say, param 0x24): `#face1#Look, I bought this #b#i<item>,Count:1:# #t<item>,Count:1##k!`
4. EFFECT 08 (item gained): 01, the item, int 1, then 00 ff ff ff ff.

## A locked pack (Small Townhouse, same capture)
The caretaker (say, 0x24): `#face0#You can't purchase this furnishing pack yet, sorry. Why not select another pack? `
`\r\n\r\n#b * You must complete the quest 'Episode 3: Amy's Cafe' in order to purchase this.\r\n * Episode 3`
` Prerequisites: Complete Episode 2 and collect at least 25 customizations #r(8/25)`

Built in homeShopping.py: Townhouse locked until 501024, Period until 500765 (its line not captured: the same
wording with Episode 2's quest and prerequisites).

Not captured yet: the client's request, declining, the tab while shopping runs.

## SetCollectionInfo (controller RPC 61)
Per collection: name (u16 + UTF-16), item ids (zigzag count + ints), rewards (zigzag count; each: items needed, reward
item, count, int 0), its record id (int), a byte. Then the display order (names), the item count in all (int 295),
the furnishings registered per collection (zigzag count; each: name, zigzag count, item ids; only collections with
any) and a list that was empty in every capture.

## Collecting furnishings (capture SenaMeushi-first-rebuild, 2026-11-23)
- Using a furnishing item (Housing_ConsumeItem): the item leaves Use, controller RPC 63 (CollectionAdded: wide
  collection name, int item) the first time that furnishing comes in, the controller's furniture list, EXTRA_SYSTEM_RESULT
  HousingStorageAdd, then record 64612 (`furniture=12;housing=8`). No chat line. A registered furnishing stays
  registered after it's sold.
- Selling a stored furnishing: HousingStorageRemove, 64612 (`furniture=11`), its `info/refundPrice` in Home Coins
  (4310273, no effect), then the furniture list.
- A reward (Henesys at 3 registered): the client calls controller RPC 62 (`09 01`, u16 size, object, `3e 00`, wide
  "Henesys", int reward index 0); the reward item into Use, the collection's record set (501439 `0=1`: reward
  index 0 claimed), EFFECT 08.
- A house pack (the Sunny Mushroom House Pack, 2633637): STAT_CHANGED, ITEM_USE_UNLOCK, then per part: the
  controller's unlock list gets the item, HousingUnlock (EXTRA_SYSTEM_RESULT type 15, int item), 64612's housing + 1,
  SCRIPT_PROGRESS_MESSAGE `The Sky Blue Mushroom Roof building is now available!`; then the pack leaves Use and
  EFFECT 08 with count -1.
- The Build window's Apply on the same template changes the house in place: the field state's ObjectStateList
  (slot 20: roof 2, wallFront 1, wallBack 1) and the controller's Construction picks (slot 27: per part group the grid
  key hash and the item shown, also sent with the house).
- Record 64612's housing counts the building customizations with the four starting templates' free first options
  (8).

| Collection | Record | Items | Rewards (items needed: reward item) |
|---|---|---|---|
| Special | 501446 | 45 | - (byte 1) |
| Boss | 501446 | 29 | - |
| Henesys (Mushroom House) | 501439 | 31 | 3: 2633637, 6: 2633640, 9: 2633638, 12: 2633641, 15: 2633643, 17: 2633639, 20: 2633642, 23: 2672169, 25: 2633483 |
| Antique (Period) | 501440 | 26 | 3: 2633648, 5: 2633644, 7: 2633650, 10: 2633649, 13: 2633647, 15: 2633645, 18: 2672007, 20: 2633646, 23: 2672170, 25: 2633484 |
| Ethnic (Old World) | 501441 | 21 | - |
| Christmas | 501445 | 35 | 3: 2634207, 5: 2634208, 7: 2634209, 10: 2634210, 13: 2634211, 15: 2672161, 18: 2634212, 20: 2634213, 23: 2672189, 25: 2635309 |
| LithCafe (Townhouse) | 501442 | 40 | 3: 2633655, 5: 2633651, 7: 2633784, 10: 2633652, 12: 2633786, 15: 2672121, 18: 2633785, 20: 2633787, 23: 2672171, 25: 2633485 |
| Halloween | 501444 | 33 | 3: 2634087, 5: 2634088, 7: 2634089, 10: 2634090, 13: 2634091, 15: 2671116, 18: 2634092, 20: 2634093, 23: 2672188, 25: 2635187 |
| NewYear | 501443 | 35 | 3: 2634335, 6: 2634336, 9: 2634337, 12: 2670087, 15: 2634338, 17: 2670081, 20: 2672168, 23: 2672179, 25: 2634289 |

Display order: Henesys, Ethnic, Antique, LithCafe, Halloween, Boss, Special, Christmas, NewYear.

Data files: resources/data/home-shopping-272.tsv and resources/data/home-collections-272.tsv (every pack and
collection with its item ids).
