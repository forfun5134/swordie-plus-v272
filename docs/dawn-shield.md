# Dawn Shield (Breath of Divinity ring)

Ring 1113269 *Breath of Divinity* gives the item skills 80011247-80011251.

## Skills (Skill.wz)

| Skill | Name | Data | Role |
|---|---|---|---|
| 80011247 | Dawn Shield | cooltime 60 | the cast the player presses |
| 80011248 | Dawn Shield | indiePdd 500, indieMdd 500, indieStance 100, time 60 | the buff |
| 80011249 | Divine Guardian | time 30, x 10 | after the shield breaks or runs out |
| 80011250 | Divine Shield | attack (damage 350, 10 mobs, 4 hits) | guard success |
| 80011251 | Divine Brilliance | attack (damage 150, 10 mobs, 4 hits) | guard fail |

Item text: a shield that absorbs attacks, +500 weapon/magic DEF and knockback immunity for 60 s. Using it right as an
enemy hits counts as a guard (Divine Shield), otherwise Divine Brilliance. When the buff ends it becomes Divine
Guardian.

## How it plays

1. The player casts 80011247. A hit within half a second guards (80011250); otherwise the game follows with 80011248
   and Divine Brilliance (80011251).
2. 80011248 gives the DEF, knockback immunity and the shield (`DawnShieldExHP`), sized at max HP at the cast and
   drawn as the second bar over HP.
3. Hits come off the shield first. A hit bigger than what is left breaks the shield, and HP takes none of that hit.
4. The shield drains 2 % of its size each second, never below 1, and an attack that deals damage refills 10 %, up to
   its size. The data and GMS footage give no numbers for these two, so they are our choice.
5. When the shield breaks or runs out, Divine Guardian (80011249) gives `DawnShieldWillCare` for its time. The shield
   is sent as 0 before it is removed, so its bar goes away.

## Server side

- `resources/v271-cts-local.tsv`: `DawnShieldExHP 1054 669` and `DawnShieldWillCare 1055 762`.
- `client/jobs/common/ItemSkillHandler.java`: the buff, hit absorption, the drain timer (a Job per-stat timer through
  `startCTSTimer`, stopped with the stat and bounded by the buff's time) and the refill on attack.
- Tests: `DawnShieldRulesTest`.

## Checking it

Cast Dawn Shield: the shield bar shows over HP, drains, refills on attacks, shrinks on small hits and breaks on a big
one; Divine Guardian shows on a break and after 60 s, and casting with other buffs up keeps them.

Not done: the Lv. 300+ map restriction and anything for the guard attacks (80011250/80011251).
