# How this source handles v271 (read this if you know Swordie or the 232/265 sources)

This started as the v232 Swordie source, went to v265, then jumped to v271. A lot of the old structure is still here
and still gets used, but for anything the v271 client sees, there's often a new layer in front of it that has the
final say. So if you open an old file and the numbers look wrong for v271, check the list below before assuming it's
broken. Some of these layers are temporary while the server settles; I'll clean them up once everything works.

## Buffs (CharacterTemporaryStat)

- `CharacterTemporaryStat.java` keeps the **old v265 bit numbers**. They aren't sent to the v271 client.
- What the client gets comes from `V271LocalStats` (your own buffs) and `V271RemoteStats` (other players'), which
  look each stat up **by name** in `resources/v271-cts-local.tsv` and `v271-cts-remote.tsv`. Those files hold the real
  v271 positions, pulled from the client.
- A stat that isn't in the tsv isn't sent at all. The server logs `[Buffs] X has no v271 slot` the first time that
  happens. About 30 are still in that state (Nexon removed or reworked them); they're being worked through class by
  class.
- `-1` in the enum means the stat only exists inside the server.

## Monster status (MobStat)

Same idea: `MobStat` is the old list, `life/mob/V271MobStat.java` holds the v271 bits (14 stats are gone in v271).

## Packet numbers (InHeader / OutHeader)

- Entries with a `// v271` comment are confirmed for v271.
- `UNVERIFIED_OP` means the number isn't known for v271 yet (about 590 in, 1300 out). Those features don't work until
  someone finds the number. The comment next to each says what it was in older versions.
- `resources/server.defaults.properties` turns on the packet filter (`test.fieldGate=true`) with allow lists
  (`test.fieldAllow*` for server to client, `test.fieldInAllow*` for client to server). Only listed packets get
  through, so a packet whose v271 layout isn't checked can't crash anyone. If you add or rename a packet, add it to
  the right list there too, or it'll be silently dropped. `server.properties` can override any of it.
- `test.fieldGateMode` (`log` by default, or `hold`) sets what the filter does with a packet that is not on the lists: `log` sends it and
  warns "not on the allow list" once per packet and connection, `hold` drops it. `-Dswordie.fieldGateMode=hold` or `SWORDIE_FIELD_GATE_MODE=hold` wins over the file.
- Some CharacterData sections have a switch of their own next to the lists: `test.fieldFamiliars` and
  `test.fieldBeautyAlbum` (flag 88, the Beauty Album, with `BEAUTY_ALBUM_RESULT` and `BEAUTY_ALBUM_REQUEST` on the
  lists). Set one to `true` in `server.properties` too when that file overrides it.

## V Matrix

- `VCoreData` (from `dat`) is the old v232/265 core list. It's still used for things like the starting 5th job skills.
- `skills/vmatrix/V271Matrix.java` reads v271's own core data (`Etc.wz/VCore.img`) and runs the actual v271 V Matrix
  (core groups, enhancing, the new boost system). Old-style boost cores don't exist in v271.
- Some fixes on top: Night Walker's cores are filed under Kinesis in the v271 data and get moved back on load;
  Beast Tamer (retired by Nexon) gets its core group rebuilt from the core entries that are still there.

## Key bindings

The v271 client throws away a whole key layout at login if any key holds a skill it won't allow (Final Attack style
passives, War Leap and other jump skills, a few others). `client/character/keys/FuncKeyRules.java` has the rule, and
the server sends those keys empty instead.

## Game data

The server reads the client's own `Data` folder (split `.wz` parts and `.ms` packs), an XML export, or old single-file
`.wz`. See SETUP.md step 2. The `dat` folder is built from it on first start.

## Mesos

The v271.5 client holds up to 9,999,999,999,999 mesos (1 below ten trillion, as GMS): its limit function at
`0x1409491B3` returns `0x9184E729FFF`, and the client checks against it in 24 places. `GameConstants.MAX_MONEY` is
that number; the wallet, storage and trades all stop there. Golden Maple Leaves still take mesos past their own
setting (`golden_leaf_keep`, 80 billion by default) when they're on.

## Classes

Each class's code in `client/jobs/` was written for older versions and is being checked against v271 one class at a
time. Beast Tamer is retired in GMS (Nexon turned them into Lynn); its code is still here but new characters can't
pick it. The v271 client only lets Lynn jobs use scepters, so Beast Tamer skills refuse to work. Jett is gone from
the v271 client too: a Jett on an account crashes the character select, so @job doesn't offer it.

If something here is out of date or you find another old-vs-new trap, report it in #bug-reports.
