# Swordie Plus v272

[![Support me on Ko-fi](https://img.shields.io/badge/Ko--fi-tip%20jar-1B1F3B?logo=kofi&logoColor=white&labelColor=F5A623)](https://ko-fi.com/shawnzy3) [![Join the Discord](https://img.shields.io/badge/Discord-join-1B1F3B?logo=discord&logoColor=white&labelColor=5865F2)](https://discord.gg/7PnVmPpKN) [![Project site](https://img.shields.io/badge/Site-bugs%20%C2%B7%20codex-1B1F3B?labelColor=F5A623)](https://ms.shawnzy.dev/)

*The source and every future update stay free. Nothing will ever be behind a paywall. Tips are just a thank-you with money attached.*

A MapleStory server for GMS v272.3 (Steam build 26880381), based on Swordie Plus (v232, v265.3, then v271.5). It keeps
everything the earlier versions fixed and moves it all to the v272 client: its packets, Lethe, and the Challenger
World season with Quanah. This is the first v272 release, so not everything works yet; what's missing is on the
project site.

The v271.5 server is discontinued but still supported at [swordie-plus-v271](https://gitlab.com/agentshawnx/swordie-plus-v271); its fixes are ported forward to v272.

Known bugs, the bug board for contributors, a source search and setup notes are on the project site:
https://ms.shawnzy.dev/

## Two ways to play

**Classic** - tutorials, job advancement quests, story lines and boss prerequisites as on the official servers.

**Express** - skip the tutorial, pick a job path with \@job and your job advances on its own as you level. Bosses,
the boss window and Monster Park are open without their story quests.

Every difference from the official game is a setting, see [docs/playstyle-settings.md](docs/playstyle-settings.md).
Rates (EXP, mesos, drops) are server-wide, in the `server_rates` table.

A new server starts with two Heroic worlds, as GMS has them in v272: Challenger (Challenger-Heroic) and Quanah, the
world Challenger characters leap to.

## What's in it

- v272 login, character creation and channel packets, with the v272 character data, stat and V Matrix layouts.
- Lethe, the v272 class.
- The Challenger World: Challenger-Heroic, its World Leap to Quanah, and the v272 Burning events.
- Bosses with their current patterns, from Zakum to Seren, Kalos, Kaling, Limbo and Baldrix, plus Kai, Malefic
  Star, Jupiter, Champion Raid and the Chaos Root Abyss runes.
- Epic Dungeons (Angler Company, High Mountain), Monster Park Extreme, Mirror Dungeon, guild weekly missions and
  check-in, the Auction House and Legion weekly records.
- Heroic cube shop, meso flames, gear set sources (CRA, Absolab, Arcane, Eternal) and cleaned-up boss drops.
- Quest item drops, portal and map scripts, and NPC lines for the content added since v265.

\@help in game lists the commands, and \@menu has everything in one place. GM commands: `!help`.

Coming from Swordie or the 232/265 sources? Read [docs/v271-notes.md](docs/v271-notes.md) first: some old files are
still here but v271 uses a newer layer on top of them.

## Setup

See [SETUP.md](SETUP.md): Java, MySQL, the game data, building with Maven and starting the server. The sources also
build with JetBrains Kotlin Toolchain 0.14.1 on Kotlin 2.5.0 (`./kotlin build`, `./kotlin test`); see
[docs/kotlin-toolchain.md](docs/kotlin-toolchain.md). Players use the
launcher from [swordie-plus-launcher](https://gitlab.com/agentshawnx/swordie-plus-launcher-v271), version 0.8.1
or newer (the first one for the v272.3 game).

The setup makes one admin account, **admin** / **admin**. Log in to the launcher with it, change the password (the
launcher warns until you do), then make your own account an admin under People > Logins. Step 9 of SETUP.md has the
details.

A server in Chinese, Korean or Japanese sets `text.codePage`: see Servers in other languages in SETUP.md.

## Credits

Swordie was made by its original team. None of this would exist without them.

## Contributors

People who sent fixes or improvements that made it into this source. Thank you!

- Twoal (from the Discord): the Maple Planner buttons, the boss clear check marks in Move to Boss and the Contents Guide,
  and the Quick Menu layout kept per character.
- sn00py (from the Discord): Friendship and Couple Rings bought for a friend in the Cash Shop, with the ring effect
  and \@friendship to unlink them.
- Dapsy (from the Discord): tutorial skips that left new characters stuck, the Cash Inventory trash button, Sol Erda
  Energy's "how many?" box, Scarlion and Targa, pet auto-potion slots, Battle Analysis, the Crystal Collector sale status, Phantom's Judgment Draw Manual mode, and test and GM command fixes.
- Arixal (from GitLab): login packets from a connection with no login, throwing-star and bullet sets in storage, trades and Duey,
  buy-back prices, saved weekly clears, Monster Park Extreme and Dojo records, flame rules, hidden-skill cooldowns, the Maple Guide's Monster Park button,
  Wish Unending, Polo's and Fritto's bounty coins, the Burning text, launch token and X-Forwarded-For checks, the launcher's Logs page and a restart
  loop in Start Server.bat, per-world settings, world types and the world registry, Heroic worlds, the drop table
  alignment and boss reward lists, the launcher's Worlds, World settings, Shared settings and Events tabs, scheduled
  burning event runs with their settings and rewards, Winter Countdown, and the event windows' reward display.
- Eldam (from the Discord): Grand Sacred Symbol EXP, Meso and Drop in the tooltip and the Sacred Equipment window, and
  finding that Exceptional Hammer stages and cube ceiling counters were not being saved, and tracking the Daily Gift
  window down to the character data flag that kept it closed, the Crystal Collector's GMS accounting in every world,
  the Replace answer for "(Unit)" damage skins, and upgrade slots on pet equipment.
- Asura (from the Discord): reviewed our code and set the rules it follows now (named types instead of magic numbers,
  one packet class per client handler, decode / logic / reply), the same patterns as the original Swordie base.
- irohn (from GitLab): key presets and the Custom key layout, the Settings window kept across restarts, the cube
  before/after choice in the Enhance window, and the Dawn Shield, Firestarter Ring, Ring of Torment and Lucid's
  Nightmare ring skills, Max HP from items' own Max HP/MP %, Phantom's steal list, and the range scrolls (X, V,
  Premium, Miracle, Magical and more) adding their stat, coupons without an item script, the Soul Collection pages and
  the Luna Crystal window.
- Anime (from the Discord): Maple Points for GMs (!maplepoints), the Divine Wishing Bell, the Monster Collection's page
  rewards, medals and !collection, and the active Special Node's skill in the V tab.
- UFO (from the Discord): a huge batch of detailed bug reports in the forum.
- Substant (from GitLab): Erda Spectrum and Midnight Chaser, the Arcana and Lachelein daily games.
- Sn00py (from the Discord): other players see every ring you wear.
- pigu (from GitLab): Bowmaster fixes (Quiver Barrage, Inhuman Speed, the birds, Speed Mirage, HEXA Arrow Blaster and more), item-linked chat, and Item Burning Plus's
  boss missions, the Hyper Burning MAX gifts and the Challenger World event window.
- Senabun (from GitLab): pets kept out of the maps that don't allow them, Riena Strait's sailing map included, and the
  Heliseum story steps that left the questline stuck, Wild Hunter's Lure Beacon placement and the Combo Kill orbs
  dropping where the monster died.
- Knight (from GitLab): Honor EXP from Medals of Honor showing up within seconds.
- Sephiroth (from the Discord): macOS support, from the launcher starting the game on a Mac to Mac players getting
  into the game after picking a character.