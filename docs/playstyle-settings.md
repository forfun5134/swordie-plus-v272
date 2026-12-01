# Play-style settings (v271)

Every quality-of-life change that separates Swordie Plus from a GMS-like game is a setting (`ServerFeatures.java`). Each
world has its own value of every one of them: the launcher's Game page, **World settings** tab, edits one world at a
time. Four settings are shared by every world, `autosave_minutes`, `reset_time_zone`, `connection_idle_seconds` and
`atomic_char_save` (**Shared settings** tab, with the rates). Rates (EXP, meso, drop, NX, Spell Trace, Sol Erda and the
buffed channels) are shared by every world, as before, and the Heroic bonuses still apply on top of them where they did.

A world's values are in `world_feature_values` (one row per world and setting: its saved value and the initial
default a reset goes back to), its profile in `world_feature_profiles` (where its values came from, its revision) and
each change in `world_feature_log`. `server_features` now holds only the shared settings that are read; how a
server gets each world's values is in [Each world's own settings](#each-worlds-own-settings).

## How a character plays
The Classic / Express choice is gone: there is no play style question, and a stored choice is ignored.
- Every class tutorial and story plays as on the official servers, with the game's own SKIP / PLAY story screen where
  the class has one (`story_skip`). Bosses, the boss window and Monster Park need their story quests (one rule:
  `ContentAccess`); Spiegelmann/Legato offer to skip only what has been outleveled (while `arcane_skip` is on).
- A job path chosen with `@job` (or @menu > My character) from level 10 makes the job advancements automatic
  (`job_paths`).
- **Burning**: started from the character select Burning button or @menu > My character, and can be ended early
  (@menu > My character, `@burning end yes`). An account can burn up to 5 characters at once (as on GMS, the offer is skipped at
  the limit). Burning characters keep every quest. Each start uses one of the account's limited burns, see below.

## Settings that shape how characters play

Default is the catalogue's default (the Swordie Plus preset); GMS-like is what a new Interactive world starts with (a new
Heroic world starts from the Heroic preset).

| Key | Default | GMS-like | What it does |
|---|---|---|---|
| `job_paths` | on | off | @job job paths (automatic job advancements); off, @job says job paths are off. Characters without a job path advance through their class's job quests and the 5th job questline, as on the official servers. |
| `story_skip` | on | on | Heroic worlds only (Interactive worlds always show it, as GMS does): the SKIP / PLAY screen at a tutorial's start (SKIP = level 30, 2nd job, job story quests done). The Heroic preset turns it off. |
| `burning` | on | **on** | **new** - Hyper Burning MAX / Burning Beyond: character select button, @menu; end early. Off: no new Burning characters. While a burning event run (Tools > Events) holding Hyper Burning MAX or Burning Beyond is active in this world, the run decides that burn instead, whatever this is set to. |
| `character_slots` | 0 | 0 | **new** - character slots per world. 0 = official: character select opens only the login's own slots (4 to start, one more per Character Slot Coupon), as on the official servers. Any other number (up to 54): every login has at least that many slots in this world; it doesn't change the login's own count, so other worlds are not affected, and coupons still add to the login's own count. A login never loses slots it already has, and a world where it has more characters shows them all. Challenger Worlds and Quanah keep their own counts. Replaces `max_slots` (Every slot open), which every world now has off. |
| `extra_inventory_slots` | 0 | 0 | **new** - extra inventory slots. 0 = official: the Equip, Use, Set-up and Etc tabs start with 48 slots each and grow with Cash Shop slot coupons. Any other number: each of those tabs opens at least 48 plus that many (up to 128) when a character is made or logs in. Tabs that are already bigger stay as they are; turning it down never closes a slot or hides an item. |
| `extra_storage_slots` | 0 | 0 | **new** - extra storage slots. 0 = official: storage starts with 20 slots. Any other number: each account's storage opens at least 20 plus that many (up to 128) when the account is made or one of its characters logs in. A bigger storage stays as it is; turning it down never closes a slot or hides an item. Beauty Album, familiar storage and the second pendant slot are official on every world (what a character already has stays open). |
| `home_shopping_time` | 100 | 100 | **new** - how long a caretaker's Home shopping trip takes, in percent of the official time (0 to 100; at 10 the 6-hour packs take 36 minutes; 0 = instant, the furnishing handed over right away). The Shopping bonus comes off first; a shortened trip ends on the next whole minute. Houses, customizations and furnishings are earned as on GMS (the old `home_unlock_all` is gone; a saved value is ignored). |
| `plus_gift_boxes` | on | off (GMS-like); on (Heroic) | the eight Plus Gift Boxes, once per account, at levels 30, 50, 60, 80, 90, 110, 120 and 150. An opt-in extra in the GMS-like preset; worlds that already exist keep their saved value. |
| `reset_time_zone` | America/Los_Angeles | UTC on a new server | shared by every world: the zone daily, weekly and monthly resets turn in (GMS resets at 00:00 UTC). A new database (sql/init, FRESH) is given UTC; an existing server keeps its saved zone, or Los Angeles if it never saved one. Takes effect at the next start. |
| `burning_free_hyper` | 2 | 2 | **new** - Hyper Burns each account can start for free, for its lifetime. |
| `burning_free_beyond` | 1 | 1 | **new** - Burning Beyonds each account can start for free, for its lifetime. |
| `burning_skills` | off | on | **new** (v272) - a Burning character holds the Hyper Burning MAX passive to 260 and the Burning Beyond passive after (Skill.wz 80000936 / 80000940: All Stats +30, ATT/MATT +30, Boss Damage and Ignore Defense +20%, Max HP/MP +1,500, Bonus EXP +20%, Arcane Power +100, Beyond also Sacred Power +100). |
| `hyper_blink` | off | on | **new** (v272) - Hyper Blink: Spiegelette's Spirit (80000937, EXP obtained +5,000%) for a Hyper Burning MAX character from 200 until 260. While a burning event run holding Hyper Burning MAX is active in this world, the run's own Hyper Blink setting decides instead. |
| `burning_level_rewards` | off | on | **new** (v272) - the event's level rewards (`resources/data/burning-level-rewards.tsv`), once per account, the first time a level is reached while burning. While a burning event run is active in this world, the run's own level rewards setting decides for the characters burning in it. |
| `tera_burning` | off | on | **new** (v272) - Tera Burning for new Challenger World characters: +2 levels per level up from 10 to 200, up to 3 characters per account, no burn used (character select Burning button, `@burning tera`). Only with `challenger_world` on. While a burning event run holding Tera Burning is active in this world, the run decides it instead, whatever this is set to. |
| `challenger_world` | off | off; on in a Challenger world | **new** (v272) - this world is a Challenger World, see [Challenger World](#challenger-world-v272). A new world numbered as one of the client's Challenger worlds (48, 49 Challenger-Interactive, 52 Challenger-Heroic, 54; Etc.wz BurningTypeInfo/100) starts with it on. |
| `challenger_leap_world` | -1 | -1 | **new** (v272) - the world a Challenger World character moves to in the season's World Leap; -1: no World Leap. |
| `boss_ui_ignore_quests` | (GameConstants) | off | the boss window's teleport buttons and the boss entries (window Enter, entry NPCs) work without story quests, for every character. |
| `arcane_skip` | on | off | Arcane River / Grandis story skip: Spiegelmann offers an outleveled area at the level up, and when talked to. |
| `arcane_skip_symbols` | on | off | the skip also gives the area's symbol. |
| `arcane_weekly_minigames` | off | off | Spirit Savior / Midnight Chaser instant clears. |
| `erda_request_daily` | on | off | **new** - Erda's Request (504608) every day per character, 3 Sol Erda. Off (official): weekly (Monday), the reward once per account: 9 Sol Erda + 90 fragments (`AccountWeekly`). |
| `epic_dungeon_runs` | unlimited | official | **new** - Epic Dungeon runs. Official: 2 runs per account a week, one dungeon per character (Thursday; a run counts on its first entry or Express Pass). Every character weekly: every character clears each Epic Dungeon once a week. Unlimited: a run can start again as soon as the clear reward is claimed (full reward each clear); no weekly or account limit. |
| `monster_park_unlimited` | on | off | **new** - Monster Park clears without daily limits or tickets (first-clear coins once a day). Off: 7 a day per character, 14 per world, 2 free. |
| `monster_park_extreme_unlimited` | on | off | **new** - Monster Park Extreme without the weekly limits. Off: 1 a week per character, 2 per world (Thursday). |
| `arcane_weekly_unlimited` | on | off | **new** - Arcane River weekly content and its instant clears without the weekly limit. Off: 3 a week per character (Thursday). |
| `onboarding_tips`, `next_helper`, `sprout_bonus`, `rested_exp` | on | off | new player helpers. |
| services, `cmd_*` | on | off | @go, @gear, @joinguild, @transmog have their own `cmd_*` switch; @burning follows `burning` (and `tera_burning`), and @str/@dex/@int/@luk always work like @menu's Ability points page; @sell, @storage, @enhance, @optimize, @vmatrix and @rebirth follow their service (`remote_*`, `rebirth`) and say so when it is off; @shop lists the shops `remote_shops` allows. |
| `rebirth` | on | off | **new** - characters can be reborn (Lawry, `@rebirth`, `@menu`). Off: nobody can start a rebirth; characters already reborn keep theirs. |
| `mob_spawn_rate` | 175 | 100 | percent of a map's own monster amount (Map.wz mobRate). |
| `mob_capacity_max` | 60 | 60 | the most monsters a map holds with one player in it. |
| `mob_capacity_max_busy` | 90 | 90 | the most monsters a map holds with 5 or more players in it, at most twice its one-player amount. |
| `mob_spawn_spacing` | off | off | **new** - a respawning spawn point waits while a monster is within 100 pixels of where it lands them. A first monster and timed spawn points (area bosses) don't wait. |
| `winter_countdown` | on | on | **new** - the Winter Countdown event (Cassandra, Lv. 101+) between the three dates below; off: not listed, nothing in it can be used. |
| `winter_start`, `winter_dday`, `winter_end` | 20261007, 20261111, 20261124 | the same | **new** - the event's dates (yyyyMMdd, the server's time zone): start, D-day (the first Winter Gift day; the countdown ends the day before) and end. The D-day must be at least 6 days after the start and the end at least 13 days after the D-day; a save that breaks this is refused. The Special Mission runs until 5 days before the D-day. The game's window keeps the 2026 dates in its picture and shows its Special Mission buttons only on them: on other dates Cassandra offers Fill, the EXP coupons and the Special Gift. |
| `winter_pass_price` | 3000 | 3000 | **new** - Maple Points per Winter Pass use (0-1,000,000). |
| `winter_kills_per_fill` | 2000 | 2000 | **new** - Special Mission kills per fill (1-1,000,000); the window always reads "2,000 enemies". |
| `winter_fills_per_week` | 5 | 5 | **new** - Special Mission fills per week (1-5; the window stops offering Fill at 5). |
| `sunny_sunday` | sundays | sundays | **new** - Sunny Sunday: every Sunday (server time zone) the Special Sunny Sunday window shows at each map entry and its perks apply (`resources/data/sunny-sunday.tsv`: runes every 10 minutes and a 10-minute rune cooldown, +100% rune EXP buff, +300% Combo Kill orb EXP, 250% Monster Park clear EXP, 2x hunting Sol Erda). On / off: always / never, whatever the day. |
| `heroic_boss_min_damage` | 5 | 5 | **new** - Heroic worlds only: the share of the damage dealt to a boss a fighter needs to get its rewards and crystal. 5 is GMS Heroic; 0 gives every fighter the rewards. |
| `equip_drop_chance` | 119 | 119 | **new** - ordinary monsters drop one armor or weapon of their level band (level ±10, `resources/data/equip-drop-catalog.tsv`) when the killer is within 10 levels; class-only or every class follows `equip_drops_for_killer_only`. The chance per 10,000 that a kill drops that equipment, before the drop rate and drop-rate gear (GMS about 1.19%). 0 = off: monsters drop only the equipment on their own drop table. |
| `home_furnishing_drop_chance` | 100 | 100 | **new** - the chance per 10,000 (before the drop rate and drop-rate gear) that a boss clear drops its Home trophy furnishing (`resources/data/home-boss-furnishings.tsv`: the boss and difficulties from the MapleStory Wiki's Home/Furnishings list). GMS publishes no rate, so 100 (1%) is a guess. 0 = off. |
| `generic_level_drops` | on | off | now only the level-banded potions and food; equipment comes from `equip_drop_chance`. |
| `luck_boost` | 200 | 100 | **new** - percent of the official odds for every random power gain (`GameConstants.boosted` / `boostedOdds`): drop potential ranks, cube and meso reset rank-ups, flame tiers above the most common one, Star Force success (destroyed share of a failure unchanged), scroll / Spell Trace / potential scroll / mastery book success, Inner Ability and familiar rank-ups, Exceptional Enchant. Capped at 100%. 100-1000. `scrolls_always_succeed` and `star_force_always_succeeds` override it for what they cover. |
| `star_force_blue_max_stars` | off | off | **new** - on: an item at its max stars shows them blue (Amazing Enhancement stars). Off: they stay yellow, as on the official servers; a character's items change at their next login or when an item's stars change. Off in every preset. |

The GMS-like preset also turns off auto-loot, item vac, the loot filters (quest items still only drop while a quest
needs them, as on GMS), free/always-succeeding enhancing and the custom EXP curve, and turns boss cooldowns on (see `ServerFeatures.Preset.GMS_LIKE`).

## Each world's own settings

### The update: automatic

Updating needs nothing but the normal package update and a start. The first start of the new build makes the tables
(`sql\migration\V273_World_Feature_Profiles.sql`) and then, before any world, channel or login opens, gives every
world its own copy of what the old shared settings played: a valid saved row in `server_features`, otherwise the
`features.preset` value, otherwise the default. Every world gets the same copy whatever its type: an imported Heroic
world keeps what it played with and doesn't switch to the Heroic preset. Every world of the world registry is included,
open or not (see [New worlds](#new-worlds)), and so is a world an account is in that has no record (kept for recovery,
not listed on the Game page; it comes back with its settings when a start reopens it).

- A restart-only change that was saved and waiting for the restart is what the first upgraded start plays, as the old
  server would have.
- The copy is checked against the old rules before it is committed, in one transaction. Rates, the shared rows and their
  history are only read. If anything fails (an invalid copy, the database going away), nothing is kept, the start stops
  with the reason and opens no port, and the next start tries again by itself. A start never plays substituted defaults.
- Later starts load each world's settings. They never copy again or overwrite an edit, and changing `features.preset`
  afterwards changes no existing world.
- The old rows stay in `server_features` and `server_feature_log` as the record of what was copied. For world settings
  they are no longer read: editing them with SQL, or from a tool that writes `server_features` or only reloads it,
  changes no world. The admin API's shared view lists them as unused rows. An invalid row is reported in the log at the
  copy (`[World settings] server_features: ... Those rows stay as they are`) and the world gets the value the old server
  used instead.
- A start that runs new migrations backs the database up first (`backups\db`, kind `migration`; while
  `db.backup.beforeMigration` is on and `mysqldump` is found, otherwise it warns and goes on). That backup is the record
  of the database before the update. Going back to an older build after playing on the new one isn't automatic: the old
  build doesn't read the world tables and plays the old shared rows, and restoring the backup also undoes everything
  played since.

### Initial defaults and reset

Each world keeps the defaults it was set up with: an imported world the preset's (or catalogue) values without the saved
rows, a new world its type's preset. Reset on the World settings tab goes back to those initial defaults, not to what a
later package's preset says. Applying a preset stages its values for the selected world only; it changes neither the
world's type nor the shared settings or rates.

A setting that a later build adds gets, in each world, the value of that world's origin: an imported world the old
rules' value for the preset it was imported with, a new world its preset's. Existing values are never rewritten. For
example `beauty_album_coupons` is on in an imported world only if the import's preset was Heroic, whatever the world's
type, and on in every new Heroic world; turn it on per world where it's wanted.

A migration that renames a setting's key, changes its unit, narrows its range or removes a choice must convert
`world_feature_values` (every world's saved and default value) as well as `server_features`. A renamed key otherwise
gives every world its preset's value again, because `WorldFeatureBootstrap` adds it as missing. A kept value outside a
narrowed range or a removed choice stops the start (`WorldFeatureStore.java:111-118`).

### New worlds

Worlds are made, launched, closed, reopened and deleted on the launcher's Game page, **Worlds** tab (the world registry,
`SETUP.md` "The update to the world registry"); the world files only seed the first start. A world made there is
written together with its game settings in one transaction: an Interactive world gets the GMS-like preset, a Heroic
world the Heroic preset. The rates aren't touched: a new world plays the shared rates as they are. A world is its
number, never its name, so a world that isn't launched can be renamed (another number) and keep its settings.
Changing a world's type resets its game settings to the new type's preset (saved values and reset defaults, with a
history entry): at once for a world that isn't running, and at the next start for a live one, and only while no
character has been made on it. Deleting a world that never had a character also removes its settings; making the
same world again starts from the type's preset.

A world's states are Not launched (made, never opened to players), Opens at the next restart, Live, Closes at the next
restart and Closed (opened before, hidden now, its characters and settings kept). Launch, close and reopen only save
the registry: the world changes at the next start, and until then the change can be cancelled. Starting a server
whose registry has a world open that the settings weren't made ready for (a change in that moment) stops it before any
world is made; start again.

### Saved and in effect

- A setting that applies at once is in effect in that world as soon as Save answers. A restart setting is saved and
  applies at the next start; the page shows saved against in effect and which changes wait for a restart. Saving never
  restarts the server, and the restart is the whole server's, not one world's.
- The settings of a world that isn't launched or is closed can be saved; they apply at a start that runs the world.
- A save that went through but couldn't be read back says so (saved, not applied yet); reloading the world on the page
  puts it in effect. When the server can't tell whether a save went through, load the world again before saving again.
- Two admins at once: a save made against an older revision is refused with nothing written; load again and redo the
  change. A save to one world never lands in another.

### Older launchers and test servers

- An older launcher on a server whose registry has exactly one world (not launched and closed ones count) still sees
  one list and saves it: world settings go to that world, the shared ones to the shared settings. With two or more
  worlds it is refused with "This server has N worlds in its registry, each with its own game settings, so there is no
  single set to show or save: a world-aware launcher is required. ..." and nothing is saved; its rates page still works.
  Launcher 0.4.12 still lists the worlds and edits their settings (the list keeps its old fields: `enabled` means this
  start runs the world, `active` that it is up); it has no Worlds tab, and forwards only the login port and 8585-8604. An older launcher's
  section reset on an Interactive world is refused whole when the section keeps a custom value of a Heroic-only setting;
  use the new launcher there.
- A test server (`test.readMostly`) shares the live database: it only reads the world settings, and every settings save
  is refused ("This test server (test.readMostly) shares the live server's database and never saves settings").
  Until the live server has run this update (and set up every world the test server lists), it stops with "Start the
  live server once with this update first, then start this test server again." Its standalone rates page still saves
  the live server's rates, as before.
- The exports for the desktop Server Control app (`control\definitions.json`, `control\features-active.json`) are
  version 2: see `SETUP.md`, "Where each setting lives".

## Limited burns and burning events
An account can start a limited number of burns (`BurnAllowance`): its free amounts, plus gifts from events, minus what it
has used, with Hyper Burns and Burning Beyonds counted apart. A burn spends a free one first, then a gift, and having used
more than the free amount never eats a gift. A burn is used when it starts: ending it early or deleting the character gives
nothing back. A Hyper Burn rolling into Burning Beyond at 260 spends nothing more. A Burninator item spends nothing. Used
counts are in `coin_rewards` (kind `burn_used`), seeded once from the account's characters.

An admin schedules a gift in the launcher (Tools > Events): a date or now, a burn type and an amount (`ServerEvents`, table
`server_events`, made on first use). It's given once on a one-minute check, or at the next start if the date passed while
the server was off, and it can be cancelled until then. It goes to accounts whose login was created by its date (a login with
no creation date counts), and is kept until used. Players get a world notice, and a message once per gift at their next login.
The character select Burning button shows only with a Hyper Burn left, as its clock is outside the client's Burning Beyond
window; a Burning Beyond is started in game.

## Burning events in v272
The levels come from the client's data, `resources/data/burning-events.tsv` (Etc.wz EventCharacterBurning.img,
`BurningWindows`): Hyper Burning MAX +4 per level up from 10 (Zero 100) to 260, Burning Beyond +1 from 260 to 280
(start at 260-278; was 270 and 268 on 271.5), Tera Burning +2 from 10 to 200 (3 characters, Challenger World only).
A Challenger World character's Hyper Burning MAX is its own event (dialog type 100, +4 from 11 to 260), as on GMS.
The flame shows its event's dates while they last, and wider dates after them, so it stays on this server.
Starting a Hyper Burning MAX at 200+ or a Burning Beyond writes the start level to the quest-ex record the client
reads (101242 / 102450 `startlevel`). A Hyper Burning MAX also gets the records GMS v272 writes for the event window:
each level gift still ahead (101244-101527, Lv. 200-260) `start=1`, the progress check 101423 `before=<level>`, and in
a Challenger World the season and start level (101242), the burn's expiry (102449) and World Inside the Hat's last
stage (102448 `final=0`); its first entry afterwards shows the Hyper Burning MAX start effect and notice. The login clock is moved into the Hyper Burning MAX window only when the real
clock is outside it, so the character select Burning button keeps working after GMS's dates. The character select
dialog's Tera answer (type 3) starts Tera Burning.

## Challenger World (v272)
A new v272 server opens one world, **Challenger** (world 52, `resources/world/Challenger.properties`): the Heroic
rules with `challenger_world` on, as GMS's Challenger-Heroic world, and the v272 Burning events on (`burning`,
`tera_burning`, `burning_skills`, `hyper_blink`, `burning_level_rewards`). The client draws world 52 with its own
Challenger button and opens its Challenger-only dialogs (the Hyper Burning MAX of type 100) only in worlds 48, 49, 52
and 54, so a Challenger World should use one of those numbers. To play a normal world instead, make Bera (or any
other name) on the launcher's Worlds tab and close Challenger, or turn `challenger_world` off on its World settings
tab; before the first start, `world.enabled` in the world files picks the worlds (Bera.properties is there, off).
A server that already started keeps its worlds: the files are read only at the first start.

A world with `challenger_world` on keeps the rules of its type (Heroic or Interactive) and adds GMS's Challenger World
Season 4 (`ChallengerWorld`, `ChallengerMissions`, `ChallengerLeap`):
- An account has at most `event.challenger.maxCharacters` characters there (5). The first character made ties the
  account to that Challenger type for good (`coin_rewards` kind `challenger`, key `lock`): it can't make a character in
  a Challenger World of the other type, even after deleting all of them.
- No Legion window, link skill transfer, Monster Collection registration, character slot or storage expansion, and the
  Cash Shop refuses the items in `resources/data/challenger-cash-blocks.tsv` (Character Slot Coupons, House Wedding
  Ticket).
- A new character's Equip, Use, Set-up and Etc tabs start at `event.challenger.inventorySlots` (48, as on GMS; the job
  advancements grow them), and its first entry gives the creation gift (`resources/data/challenger-gifts.tsv`) to the
  account's first 5 characters; Tera Burning's gift comes with the first entry after it starts.
- While the season runs (`event.challenger.start` to `end`, UTC), level missions (260-290) and boss missions (a clear
  alone, or in a party of one) give the account Challenger points and Challenger Coins, Advanced Challenger Coins for
  the hardest bosses, once each (`resources/data/challenger-missions.tsv`); 5,000 kills within 20 levels in a week pay
  the weekly mission (one a week, Wednesday). Points reach the tiers of `resources/data/challenger-tiers.tsv` (Master
  and Challenger also need the Mayrin missions), each giving its medal. The client's quest log shows the missions as
  their Quest.wz quests; the Challenger World window, the coin shop and the seasonal missions are not built yet.
- World Leap: while `event.challenger.leapStart` to `leapEnd` runs and the world names a `challenger_leap_world` of the
  same type that isn't a Challenger World, a character asks with `@worldleap yes` and moves the next time its login
  picks this world on the world list (out of its guild, not married, its name free there).

The season settings are in `resources/server.defaults.properties` (`event.challenger.*`); server.properties can change
them for a later season.

## Winter Countdown
Progress is per account in a world (table `winter_countdown_accounts`, V329): check-ins, gifts, Winter Pass uses and the
Special Mission are the account's, every character of it sees them, and a gift is claimed once; kills by any of its
characters count. Each claim is recorded on the account's row in one transaction before its items are given, and only
when they all fit. The character's quest records 102601 and 600180-600183 are written from the row for the window.
Progress made per character before this (the event's first build) isn't carried over. The launcher reads every world's
values and the rewards at `GET /api/admin/events/winter-countdown` and saves them as world settings.
The rewards (the window's 30 item slots and the three tooltip items: the two EXP coupons and the Special Gift) are per
world too: a world gives the client's own unless its admin changed a slot in the launcher (tables
`winter_countdown_rewards` and `winter_countdown_reward_revisions`, V332; `GET ...?contract=2` lists them,
`PUT .../{worldId}/rewards` saves them). A slot whose count the window doesn't draw gives one. The old
`loadins/EventRewards.json` is gone.

## The shared rule (`ContentAccess`)
`unlocksAll(chr)`: only bots that skip the stories (`ServerHooks.skipsStories`: journey and rebirth bots). Players go
by quest. Used by: the boss window (`BossUiAccess.isBypassOn`, which also follows `boss_ui_ignore_quests`) and with it
the boss entries (`BossPrereqModule.needsPrereqs`), Monster Park (`questGateOpen`), Princess No, the Cernium story start and the
level-up unlocks (`LevelUnlockModule`).

## Queued (approved ideas, not built yet)
- 3: "Skipped story" journal / catch-up with level-scaled rewards.
- 7: boss ladder hints after each level band.
- 8: quest-guide QoL (auto-track, go-to-NPC for accepted quests, faster travel between visited towns).
- 9: story express for alts (account already finished a region).
- 10: v271's own GMS systems (Tera Burning, Challenger-style events) on unless toggled - needs the v271 event data checked.
  v272 builds Tera Burning and the Challenger World as settings (above); they stay off until a world turns them on.
- Per-player rates (separate system, later).
