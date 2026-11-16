# Bypass Keys (v271.4)

Cash items 5502000-5502015: drag one onto an equip slot and that slot takes gear up to the key's level above the
character, for 30 days. Found by reverse engineering `client-v271.4/MapleStory.exe` (image base `0x140000000`)
statically and with Frida. Confirmed working in game 2026-11-07.

## What was wrong, and the fix

Using a key sent `USER_CONSUME_CASH_ITEM_USE_REQUEST` and the server logged `Cash item 5502012 is not implemented`:
nothing took the key, and nothing told the client. Even with the server allowing the gear, the client would refuse
it, because it does its own level check from the keys it knows about, and those come only from quest-ex records
12300-12320.

The fix, all three needed:

1. **Handle the use request**: for an item with `minusLevel` and `selectedSlot`, read the trailing `int equip slot`,
   check it as the client does, store the slot's key (`BypassKeys.use`) and take the key
   (`BypassKeys.sendUseResult`).
2. **Tell the client**: write the slot into quest-ex record 12300 in the client's format
   (`<slot>=<yyMMddHHmm><level>`) and send it as a quest-ex `MESSAGE`. The record is saved with the character's
   quests, so the client gets it again at login.
3. **Let the server's equip check count it**: `Char.getEquipRequirementFailure` adds the target slot's key level
   (`BypassKeys.levelBonus`) to the character's level.

Plus the item data: `minusLevel` and `selectedSlot` weren't loaded before (ItemData dat part version 15).

## The items (Item.wz Cash/0550.img)

| Ids | Family | `selectedSlot` (equip slots) |
|---|---|---|
| 5502000, 004, 008, 012 | Armor | 1 cap, 51 shoulder, 8 gloves, 7 shoes, 5 top/overall, 6 bottom, 9 cape, 50 belt |
| 5502001, 005, 009, 013 | Weapon | 11 weapon, 10 shield / secondary |
| 5502002, 006, 010, 014 | Accessory | 26 pocket, 17 pendant, 15/16/12/13 rings, 3 eye, 4 earrings, 2 face, 31 pendant 2 |
| 5502003, 007, 011, 015 | ETC | 56 badge, 49 medal, 1000-1003 dragon, 1100-1104 mechanic |

`info/minusLevel` is 5, 10, 20 or 30 (in id order), `info/addTime` 2592000 s (30 days), `info/maxDays` 365.
The loader keeps `minusLevel` and `selectedSlot` (`ItemInfo`, ItemData dat part version 15).

## Client side

- The key is a cash item of type `0x70` (`0x14099AC00`). Dropping it on the equip window goes through the cash-item
  use builder `0x1459B5B10` (case `0x70` at `0x1459BCA08`), which first runs `0x1459C64E0(item, slot)`:
  - characters with Empress's Might (skills 74 / 80) can't use keys;
  - the slot must be in the key's `selectedSlot`;
  - the slot's current key (`0x14077C890`) must be none or the same level (message `0x30D8`);
  - the new end time (later of now and the current end, plus `addTime`) must be within `maxDays` (`0x30D9`).
  Then it sends `USER_CONSUME_CASH_ITEM_USE_REQUEST`: `int 0, int tick, short cash slot, int item, int equip slot`.
- The keys live in `CharacterData+0x1384` (equip slot → `{int level, FILETIME end}`), filled by `0x145AB3860` from
  **quest-ex records 12300-12320** (the table at `0x1478ED530`), on login and whenever one of them changes. Each
  property is one slot:

  ```
  <equip slot>=<yyMMddHHmm end time, client clock><level, 2 digits>
  11=261207153030;     weapon slot, 30 levels, until 2026-12-07 15:30
  ```

  The value is parsed by `0x140E82000` (12 characters: year-2000, month, day, hour, minute, level). The key may carry
  a `p` before the slot number; the client takes what follows it.
- `0x14077C890` answers for a slot; for an overall (`1050xxxx`) on the top slot it takes the better key of the top
  (5) and bottom (6) slots.

## Server

`client/character/items/BypassKeys.java`:

The handler keeps the three steps apart: `ItemHandler` reads the equip slot from the packet, `BypassKeys.use` works
out the result (a typed `UseResult`: a `Refusal`, or the slot's new key) and changes only the record, and
`BypassKeys.sendUseResult` replies (takes the key item, sends record 12300 as a quest-ex `MESSAGE`, chat line).

- `use`: the client's checks again, then the slot's key is set (same level: the time is added). All slots are kept
  in 12300; the client reads every record.
- `levelBonus`: the levels a slot's live key takes off; `Char.getEquipRequirementFailure(equip, leaving, position)`
  adds it to the character's level (`InventoryHandler` passes the target slot).
- `expire` / `sendExpiry` (every field entry): run-out keys leave the record, and gear their slot can no longer hold
  goes back to the Equip inventory (it stays on, with a message, when the inventory is full).

## Checking it

- Use a key on its slot: chat says until when; the record 12300 reaches the client
  (`SELECT questmanager_id, qrvalue FROM quests WHERE qrkey = 12300;`).
- Equip gear up to the key's level above yours on that slot; one level more is refused.
- A key of another level on the same slot is refused by the client.
