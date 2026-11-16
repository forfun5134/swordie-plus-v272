# Key presets and the Custom key layout (v271.4)

How the v271 client stores key bindings, and what the server has to do so that presets 1|2|3, Apply and the
account-wide **Custom** layout work. Found by reverse engineering the client (`client-v271.4/MapleStory.exe`, image
base `0x140000000`).

## What the player sees

- The Keybindings window has **presets 1 | 2 | 3** and an **Apply** button.
- A **Custom** window, where the player edits a layout and presses **Save**. Custom is shared by every character on
  the account.
- A **Reset** dialog: Default / Secondary / Mac / **Custom**. Custom is greyed out until a Custom layout exists.

## The three things the client keeps

| What | Where the client keeps it | Where it comes from at login |
|---|---|---|
| Presets 1-3 (4 slots, index 0-3; the UI shows 0-2) | key manager `0x148CDAA50`, `0x718` bytes a preset | `FUNC_KEY_MAPPED_MAN_INIT` (2877) |
| Active preset (which of 1-3 is in use) | — | quest-ex record **100972**, key `no` (0-3) |
| Custom layout (account-wide) | edit buffer `0x148CDA1B0`, saved `0x148CDA370` | **world-share record 532** (keys) and **537** (quick slots) |

The login key packet (2877, client `0x143811EB0`) carries the 4 presets and the quick slots only. It **resets the
Custom buffers to the job's default keys** (`0x143814980`) and then reads the Custom layout from the world-share records.

## Client → server: `FUNC_KEY_MAPPED_MODIFIED` (527)

First byte = type.

| Type | Body | Sent by | Meaning |
|---|---|---|---|
| 0 | `byte preset, int -1, byte n, n × (byte key, byte type, int value)` | `0x1438137D4` | save preset `preset` (only the keys that changed) |
| 1 / 2 / 6 | `int item` | | pet HP / MP / all-cure potion |
| 3 | `byte preset` | `0x143815D90` (Apply, `0x1447C826A`; preset hotkeys, command ids `0xCC-0xCF`) | Apply / select preset |
| 4 | `byte` | `0x143816290` (answer to dialog `0xBB8`) | a yes/no; not needed by the server |
| 5 | `byte n, byte hasQuickslots, n × (byte key, byte type, int value)`, then if `hasQuickslots`: 32 × `int` | `0x14381348E` (Custom window Save, `0x1447D0870`) | save the **Custom** layout: the keys changed against the saved Custom, plus its 32 quick slot keys when they changed. The client copies its Custom edit buffers to the saved ones; the live keys and quick slots stay as they are |

Type 3 is only a request: the client does not switch preset by itself. It switches when quest-ex **100972 `no`**
changes (read by `0x143816340` → `0x140E8D9A0(100972, "no")`; `0x142742380` then loads that preset).

## Custom layout records (world-share)

The client looks Custom up in its **world-share records**: character data flag **19**, a map at character data
`+0x11FB`, filled by the character data's world-share list and by `worldShareRecordMessage`. Normal quest-ex records
(the quest-ex list) do **not** work: the client never looks there for these ids.

- **532** — the 89 keys. Properties `"<key index>" = value` (key name is `sprintf("%d", index)`,
  index 0-88). The client parses 532-535 into the same layout (`0x14057FB60`, called by `0x143814980` for each id
  in the table at `0x147755E00`), but GMS keeps every key in 532 and never sends 533-535 (the save's reply is one
  532 record plus 537; the login list carries 532 and 537). Keys an older server split over 533-535 are moved into
  532 at login or on the next save.
  Example: `11=61;20=27;12=49;22=0;23=1;1=46`.
  - Only the value is stored. The client works out the type from it (`0x14057F6A0`): values 0-300 map through a
    table to type 4 (menu), 5 (action) or 6 (emotion); anything else is no type. An entry is kept only when its
    type is 0, 4, 5 or 6 (`0x14057F870` → `0x14057F410` / `0x14057F3C0`), so the Custom layout holds no skills or
    items.
  - The reader starts from 89 **empty** keys (`0x143814980` clears its buffer), so a key with no property is empty.
    There is no value for an empty key: **0 is the Equipment menu** (type 4, value 0). The Save sends a key that was
    emptied as type 0, value 0; the server must then remove that key's property, not write `<key>=0`, or Reset →
    Custom puts Equipment on every emptied key (the client then keeps it on the first of them, e.g. Y instead of U).
- **537** — the 32 Custom quick slots: `"<slot 0-31>" = key code` (parsed by `0x14057FC40`, read by `0x143814BD0`).
  Without 537 the Reset dialog keeps **Custom** greyed out.

Reset → Custom calls `0x1438145E0(preset, 6)`, which rebuilds the preset from these records.

## Custom at character creation

The creation key dialog (`0x1447CA2E0`, the same dialog as Reset) asks `0x1438177A0(login = 1)` whether Custom is
available. At login there are no world-share records: it reads a flag (`0x148CDA36D`) that only the login packet
**`CUSTOM_KEY_SETTING` (24)** sets (handler `0x1439C90F0`). The client clears the flag and the layout
(`0x1438151E0`) every time it sends the name check `CHECK_DUPLICATE_ID` (`0x1439B6EA0`), which comes just before
the key dialog, so the server has to send the packet again in answer to the name check:

```
string  record 532's QR value
string  record 533's
string  record 534's
string  record 535's
string  record 537's (quick slots)
```

The client keeps the layout (`0x148CDA630`) and offers Custom. Without the packet Custom stays greyed out on the
creation screen even though it works in game.

When Custom is picked, `CREATE_NEW_CHARACTER`'s key setting is **6** (the client's own number for Custom; 0-3 are
its built-in layouts, `0x14057F0F0`). The server builds the new character's keys the way Reset → Custom does: each
stored value gets the client's type (`0x14057F6A0`: 50-54 actions, 100-106 emotions, the menu values from the table at
`0x14057F714`, minus the values `0x14057F4B0` refuses), and the quick slots come from 537.

- `CustomKeyRecords.ofAccount`: the account's layout (the first character with a 537 record).
- `Login.customKeySetting`: the packet, sent before every `CHECK_DUPLICATED_ID_RESULT` when the account has a
  layout (`LoginHandler.sendCustomKeySetting`); GMS sends it only there, not after `SELECT_WORLD_RESULT`.
- `CustomKeyRecords.toFuncKeyMap` / `quickslots`, `FuncKeyRules.customLayoutTypeOf`: the new character's keys
  (`LoginHandler.handleCreateNewCharacter`).

## Server implementation

1. **`client/character/keys/KeyPresets.java`**: one `FuncKeyMap` per preset (list index = preset 0-3; `map()` makes a
   missing one from the default keys), and `select()` for the active preset (quest-ex **100972** `no`). Beast Tamer
   keeps one map per beast mode.
2. **`handlers/user/UserHandler.java` → `handleFuncKeyMappedModified`**: type 0 writes the keys into that preset's map,
   type 3 sets the active preset and sends the record, type 5 writes the Custom layout into the world-share records
   (`CustomKeyRecords.setKey` / `setQuickslots`) and sends them.
3. **`connection/packet/FuncKeyMappedMan.java`**: `funcKeyMappedManInit(chr)` sends each preset's own map (Beast Tamer:
   the first for every preset).
4. **`client/character/keys/CustomKeyRecords.java`**: the Custom records 532 / 537. A save goes to every character
   of the account (`shareWithAccount`), as the records are account-wide. `forWorldShare` lists them for the login
   world-share list; a character without them first copies another character's of the account.
5. A new character's presets: the first is the layout picked at creation (key setting 1 classic, 2 alternative,
   6 Custom), the second and third are always the client's classic and alternative layouts, the fourth goes out
   empty (the client's default keys). `FuncKeyMappedMan` sends a missing second or third preset with its layout, and
   `KeyPresets.map` starts it from the same keys when the first save for it comes in.
6. **`client/character/CharEncoder.java` → `encodeWorldShareRecords`** adds them after the boss-clear records.

## Checking it

- Apply a preset: an out `MESSAGE` with `0D 6C 8A 01 00 … no=N;` (quest 100972).
- Save in Custom: out `MESSAGE` packets for records 532-535 / 537 (world-share messages).
- Database: `SELECT questmanager_id, qrkey, qrvalue FROM quests WHERE qrkey IN (532,533,534,535,537,100972);`
