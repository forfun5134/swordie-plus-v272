# Dawn Shield (Breath of Divinity ring) (v271.4)

Ring 1113269 *Breath of Divinity* gives the item skills 80011247-80011251. This is how the v271 client runs them and
what the server does. Found by reverse engineering `client-v271.4/MapleStory.exe` (image base `0x140000000`).

## Skills (Skill.wz)

| Skill | Name | Data | Role |
|---|---|---|---|
| 80011247 | Dawn Shield | cooltime 60 | the cast the player presses |
| 80011248 | Dawn Shield | indiePdd 500, indieMdd 500, indieStance 100, time 60 | the buff |
| 80011249 | Divine Guardian | time 30, x 10 | after the shield breaks or runs out |
| 80011250 | Divine Shield | attack (damage 350, 10 mobs, 4 hits) | guard success |
| 80011251 | Divine Brilliance | attack (damage 150, 10 mobs, 4 hits) | guard fail |

Item text: a shield that absorbs attacks, +500 weapon/magic DEF, knockback immunity for 60 s; using it right as an
enemy hits counts as a guard (Divine Shield), otherwise Divine Brilliance; when the buff ends it becomes Divine
Guardian.

## Client state machine (`0x145524440`)

Key = `state << 8 | event`, state at controller `+0xD890`.

1. Press the skill → state 1, the client sends `USER_SKILL_USE_REQUEST` 80011247 and starts a 500 ms timer.
2. Hit within 500 ms → attack 80011250 (Divine Shield). Timer runs out → the client sends `USER_SKILL_USE_REQUEST`
   80011248, then attacks with 80011251 (Divine Brilliance). The client does all of this itself.
3. When the shield temp stat (bit 1054) arrives (event 5, raised by `0x1453B532D`) → state 3 with a timer to the
   shield's end time.
4. Shield value ≤ 0, or the timer ends → the client casts 80011249 (Divine Guardian) itself → state 4.
5. When the Divine Guardian stat (bit 1055) arrives (event 7) → buff icon for the rest of its time, state 0.

## The two temp stats (local `TEMPORARY_STAT_SET`)

Read in the "late" section of the client's set decoder (`0x1413FF1BF`), after `SpiritAwakeningStack` (index 1012) and
before index 1062 / `MitsuhideDebuff` (1068). They have no generic n/r/t value (no name in the client's stat table).
The client's own encoder of the same data is at `0x14140AB01`.

| Index | Server name | Body | Client storage |
|---|---|---|---|
| 1054 | `DawnShieldExHP` | zigzag varint value, zigzag varint ms left | SecondaryStat `+0x2D20` value, `+0x2D2C` end time |
| 1055 | `DawnShieldWillCare` | byte value, zigzag varint ms left | `+0x2D38` / `+0x2D44` |

- 1054's value is the **shield HP left**. The HP bar (`0x144CBB6BA`) draws it with the same gauge as HP, against
  max HP: the purple second bar.
- The client never subtracts the shield from damage itself: the server must absorb hits and send the new value.
- Nothing extra is read for them in the reset (`TEMPORARY_STAT_RESET`) packet.

## Server implementation

1. `client/character/skills/temp/CharacterTemporaryStat.java`: `DawnShieldExHP(-1)`, `DawnShieldWillCare(-1)`.
2. `resources/v271-cts-local.tsv`: `DawnShieldExHP 1054` and `DawnShieldWillCare 1055` (no generic position, `manual`).
3. `client/character/skills/temp/V271LocalStats.java`: both in `EXTRAS_LATE` right after `SpiritAwakeningStack`;
   `encodeExtra` writes 1054 as two zigzag varints (`nOption`, remaining ms) and 1055 as a byte plus a zigzag varint.
4. `client/jobs/common/ItemSkillHandler.java`:
   - 80011248 (`DAWN_SHIELD_BUFF`): IndieDEF / IndieMDF / IndieStance from the data, and `DawnShieldExHP` with
     n = `DAWN_SHIELD_HP_PERCENT` (100) % of max HP, for the skill's time. The data has no shield size; 100 % fills
     the overlay.
   - `handleHit`: while `DawnShieldExHP` is up, the hit is taken off the shield first and the stat is resent
     (`updateBuff`). At 0 the client casts Divine Guardian.
   - 80011249 (`DIVINE_GUARDIAN`): removes the 80011248 stats and gives `DawnShieldWillCare` (n 1) for its time.
     What `x = 10` does is unknown, so nothing else is given.

## Checking it

Cast Dawn Shield: the client sends 80011247 then 80011248; an out `TEMPORARY_STAT_SET` follows and the purple shield
shows on the HP bar. Hits shrink it; when it is gone (or after 60 s) the client sends 80011249 (`F1 DF C4 04`) and
the Divine Guardian icon appears.
