# Sol Janus (HEXA common skill, v271.5)

Sol Janus (500001000) is set to Dusk (500001001) or Dawn (500001002) in its window: `HEXA_SOL_JANUS_REQUEST`
(1124, sent at `0x1454633B2`); the client keeps the choice in quest record 21770 under "500001000" (read at
`0x1454635D0`). Switching to Dusk puts the three Dawn ids on a 1 s cooldown client-side (`0x145463415`).
Neither mode is cast by hand.

## Dusk

Invisible, `info/type` 51: while the player attacks, every 3 s (`cooltime`) a volley of `bulletCount` = 9 + d(x/15)
crystals (11 at level 30) goes at monsters nearby (`HexaSkillHandler.duskVolley`, second atoms of 500001001).

## Dawn

`info/condition` = damaged: the client casts it by itself when hit (the skill request carries "User Summon Skill
System"). It summons a spirit that stays and attacks, up to `w` = 3. Each of 500001002, 500001003 and 500001004 has
its own 60 s cooldown, and the client picks which id to cast from the spirits it has out (`0x145622407`, via the
summon list at `+0x1F18`): with 500001002 out it casts 500001003, and with two out it can name 500001003 again
while that one cools down.

The server used to give all three ids 500001002's cooldown, so the second and third casts were refused. Now:

- each id keeps its own cooldown (`SkillConstants.getCorrectCooltimeSkillID`);
- while fewer than three spirits are out, a Dawn cast skips the cooldown check (`Job.canBypassCooldownCheck`,
  `HexaSkillHandler.isDawnCastWithFreeSlot`);
- the spirit gets the id cast, or the first Dawn id not out if that one is; that id goes on cooldown
  (`HexaSkillHandler.spawnDawn`); with three out the oldest makes room.

Test: `SolJanusDawnTest`.
