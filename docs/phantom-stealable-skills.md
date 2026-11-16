# Phantom: which skills can be stolen, and Fate Shuffle's request (v271.5)

## Stealable skills

The steal window (Skill Swipe on a player, `USER_REQUEST_STEAL_SKILL_LIST`) shows whatever list the server sends;
the client doesn't filter it. The server sent every skill the target had: beginner and link skills, passive Hyper
Skills, Maple Warrior, and so on. It now sends only what the client's own stealable check allows,
`SkillStealManager.stealableSkills` / `isStealable`.

The client's check is `0x140FFD780` (v271.5). Its only caller (`0x1455F8858`) tests the skill chosen for Impeccable
Memory, not the window. In order, a skill can't be stolen if:

1. It's one of 33 ids in a compare tree at the top (Illusion Step, Puncture, Raging Blow, the Evil Eye skills, Flash
   Jump, Bandit Slash, Shadow Partner, Mirror Image, Meso Explosion, Recoil Shot, Broadside, ...).
2. Skill.wz `canNotStealableSkill` is set (the skill entry's byte `+0x1D4`, loaded at `0x140F9CCCB`; e.g. Gungnir's
   Descent 1321013).
3. Otherwise an active Hyper Skill (`0x140FFD670`) can be stolen; any other Hyper Skill can't (`info/hyper` > 0, the
   entry's `+0x100`, StringPool 0x1AF3 "hyper", via `0x140F98990`).
4. Job checks follow (the skill's job group, beginner jobs; `0x141078B10`, `0x1406AE2E0`, ...), then every Maple
   Warrior (`0x140FFDA4E`: 1121000, 1221000, ..., 5321005) and a few id-range helpers. The server keeps only skills
   with a steal tab (`getTabPosBySkillId`: Explorer 1st-4th job, active Hyper Skills), which covers the job checks.

The client never looks at `psd`: passives can be stolen, e.g. Cross Surge (1311015, a buff with a passive part,
psd=1 in v271). Hidden skills (`invisible`) are left out. `canNotStealableSkill` is loaded into `SkillInfo` (SkillData
dat part version 9).

Test: `SkillStealRuleTest`.

## Fate Shuffle's request

Fate Shuffle (24141003) switches HEXA Mille Aiguilles between its two modes. The client sends the chosen mode
(24141001 or 24141002) as in-header 1142 (sender `0x1429BE000`; after the send it plays Fate Shuffle's effect,
`0x1429BE730`). `HEXA_FATE_SHUFFLE_REQUEST` was 1143 and `NODESTONE_BULK_USE_REQUEST` 1142, both placed by send-site
alignment from v265 (1136/1137 + 6); 1142 then threw (the bulk use reads two ints) and Fate Shuffle never switched.
1143 is Storm Rider's request (`0x1429C1068`, skill 400031078). No other sender of 1142 builds a packet, so the bulk
use is `UNVERIFIED_OP` until its sender is found.
