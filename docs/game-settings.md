# Game settings (Settings window, volumes) persistence (v271.4)

The Settings window (volumes, mutes, display, …) sends changed options on `USER_QUICK_SLOT_MODIFIED` (1135):
`int type, byte count, count × (int key, int value)`. Type 0 = the Settings window; type 1 = the quick settings.
The server stores each option as a property of a quest-ex record; key → (record, property name) is in
`resources/data/game-settings.tsv` (handler: `handlers/user/GameSettingHandler.java`).

## How the client reads them back (why volumes were lost)

- Option names by key: string table at `0x1472C8EB0` (`{char*, length}` pairs, key 0 = `vBG1`, 1 = `mBG1`, 2 = `vE1`,
  3 = `mE1`, 4 = `mAnd1`, 5 = `vSE1`, 6 = `mSE1`, 7 = `vSV1`, 8 = `mSV1`, 9 = `vM1`, 10 = `mM1`, 11 = `vME1`,
  12 = `mME1`, 13 = `fLoc1`, …), looked up by `0x140CC4F60(out, key)`.
- `0x140CC4A90` reads a Settings option by trying the records in the table at `0x1472C9990` **in order:
  368, 369, 370, 481** (then 101563, 101790 for the quick settings), and takes the value from the **first record
  that has the property**.

So if a property exists in an earlier record than the one the server writes to, the client keeps reading the old
value. That happened with the master / music-effect volumes: `vM1`, `vME1`, `mM1`, `mME1`, `mSV1` belong to 481 in
the tsv, but some characters had stale copies of them in 370, so changes to 481 never showed after a restart.

## The main cause: the client reads them from the world-share records

`0x140CC4A90` looks the records up with `0x140771150`, which reads the **world-share** record map (character data
`+0x11FB`, character data flag 19), not the quest-ex list. These records are account-wide in GMS. The server only
sent them as quest-ex, so at login the client found nothing, used its defaults (BGM muted, normal SFX 1, the rest 15,
master 19) and then sent all of them back in one type-0 packet, overwriting the saved values every time.

Fix:
- `CharEncoder.encodeWorldShareRecords` adds 368, 369, 370 and 481 to the world-share list
  (`CustomKeyRecords.forWorldShare(chr, GameSettingHandler.SETTINGS_RECORDS)`; a character without them first copies
  another character's of the account).
- `GameSettingHandler`: for type 0, each changed record is also sent as `worldShareRecordMessage`.

## Second fix: write where the client reads

`GameSettingHandler.readRecord`: for a Settings-window option (type 0), write it to the first record in the read
order (368 → 369 → 370 → 481) that already has that property; only when none has it, use the tsv record. The value
the client reads is then always the one that was updated.

Checking: `SELECT questmanager_id, qrkey, qrvalue FROM quests WHERE qrkey IN (368,369,370,481);` — after changing
a volume and relogging, the value in the first record holding that property must be the new one.

## Quick Menu (HUD hub icons)

The Quick Menu's Save sends `USER_QUICK_MENU_LAYOUT` (1964, sender `0x145a160f0`): `byte applyToAll, int 9,
9 × int icon kind`. The client rebuilds the hub from quest-ex 1955, properties `"0"`..`"8"` (`-1` = empty), each time
the hub is shown (`0x142332530`) and uses its defaults when none is set. `client/character/QuickMenuLayout` writes
1955 for the character, or with "Apply to All Characters" for every character of the account (the other characters
in memory, and their record saved at once), and sends it back as quest-ex. No hook is needed.

Checking: `SELECT questmanager_id, qrvalue FROM quests WHERE qrkey = 1955;`
