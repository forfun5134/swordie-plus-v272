# Setting up a Swordie Plus v272 server

This goes from a fresh PC to players logging in. It's written for Windows, but the server itself runs anywhere
Java does.

Already running a 271.5 server? Set v272 up next to it with these steps, then see
[Coming from v271.5](#coming-from-v2715): `docs\transfer-from-271.html` moves your users and characters over.

## What you need

- **Java 21 or newer** (a JDK, not just the runtime). [Adoptium Temurin](https://adoptium.net/) works.
- **Maven**, to build the server. [maven.apache.org](https://maven.apache.org/download.cgi). IntelliJ IDEA comes
  with it too.
- **MySQL 8**. [MySQL Community Server](https://dev.mysql.com/downloads/mysql/). Write down the root password you
  pick during the install.
- **MapleStory v272.3 from Steam** (Steam build 26880381, or the older 26758903: both have the same game client). The server reads its game data from that version.
- **About 8 GB of free memory** for the server.

## 1. Get the code

Clone the repo or download it as a zip and unzip it somewhere, like `C:\SwordiePlus`. This guide calls that the
**server folder**: the one with `pom.xml`, `src` and `sql` in it.

The commands below are for **Command Prompt** (`cmd`), opened in the server folder: open the folder in File
Explorer, click the address bar, type `cmd` and press Enter.

## 2. The game data

The server is v272 and the game has to match it exactly. Install MapleStory from Steam; if Steam has already
moved on to a newer version, get build 26880381 from the Steam console (Windows + R, `steam://open/console`):

```
download_depot 216150 216151 6123374576886031852
```

The launcher can also download that exact build for players with steamcmd.

The server reads the client's own game files. The easy way: in the launcher, open the cog on the sign-in screen
and pick **Set up game data** (after the first time, admins find it on the Server page). It copies them for you.

By hand: copy everything in the client's `Data` folder into a `wz` folder in
the server folder, so you end up with `wz\Base`, `wz\Etc`, `wz\Map`, ..., `wz\Packs`. The `_Canvas` folders are only
pictures and the server doesn't need them; skip them and the copy is a fraction of the size:

```
robocopy "C:\Program Files (x86)\Steam\steamapps\common\MapleStory\Data" wz /E /XD _Canvas
```

A copy keeps working when Steam updates the game. You can also point `data.wzDir` in `server.properties` at the
client's `Data` folder instead (step 6); the server only reads it. If the folder is wrong (empty, `Data` one folder
too deep, files from another version) the server tells you on start what to fix.

An XML export (one folder per .wz, like `Map.wz\Map\Map0\...img.xml`) still works too, if you'd rather have one: the
tool in `wzexport` makes it (see its README).

The first time the server starts, it builds a `dat` folder from the game data. That takes a while; after that it
starts in under a minute. Delete `dat` whenever the game data changes version, or if a first start failed partway.
Coming from a v271.5 server, copy the v272 game data over (or into a new `wz` folder) and delete `dat` before the
first start.

## 3. Set up the database

Moving players from a 271.5 server? Let the server set up an empty database here as usual, then follow
[Coming from v271.5](#coming-from-v2715) to copy them in.

Nothing to run: the server does it on its first start. Point it at a database called `swordie272` (step 4). A
v271 server keeps its own database; a v272 server never shares it. If that
database doesn't exist yet and the MySQL user may create databases (root can), the server makes it. If it's there
but has no tables, the server fills it from `sql\init\swordie271.sql` (a few seconds), then runs anything newer in
`sql\migration`. The log says what it did (`[Database setup]` lines). It never touches a database that already has
tables.

When it's done you have every table, the game data tables and one account: **admin** with the password **admin**
(change it right away: see step 9).

If you'd rather do it by hand, it's one file:

```
set PATH=%PATH%;C:\Program Files\MySQL\MySQL Server 8.0\bin
mysql -u root -p -e "create database swordie272"
mysql -u root -p swordie272 < sql\init\swordie271.sql
```

(Change `8.0` if you installed a different MySQL version.)

Anything new in `sql\migration` runs on its own when the server starts, so this only happens once. See
[Updating](#updating) for later.

## 4. Tell the server how to reach the database

Copy `database.properties.example` to `database.properties` in the server folder and fill it in:

```
url=jdbc:mysql://127.0.0.1:3306/swordie272
username=root
password=your MySQL password
```

This file stays on your PC. It's in `.gitignore`.

## 5. Build it

```
mvn package
```

The first build downloads what it needs and takes a few minutes. You get `bin\maplestory-1.77.3.jar`.

The sources also build with the JetBrains Kotlin Toolchain 0.14.1 (Kotlin 2.5.0), which needs no Maven: run
`kotlin.bat build` or `./kotlin build` in the server folder, `kotlin.bat test` for the tests. It downloads its own
Toolchain and, if `JAVA_HOME` is not a Java 21 JDK, a JDK. See [docs/kotlin-toolchain.md](docs/kotlin-toolchain.md).

The build skips the unit tests, since every release is tested before it ships. To run them yourself:
`mvn -DskipTests=false package` (or `mvn -DskipTests=false test`).
The tests run in one JVM capped at 3 GB of heap (4 GB with `-Pfull-dats`); `-Dtest.heap=4g` raises it.

### Tests with game data and a database

By default the tests read no game data (`bin\test-wz` and `bin\test-dat` are empty) and no database, so the tests that
need them skip. To run those too:

1. Link the WZ export as `bin\test-wz` (a junction, so nothing is copied):
   `mklink /J bin\test-wz "<your v272 XML export folder>"`. Remove it afterwards with `rmdir bin\test-wz`.
2. Point the database tests at an empty throwaway database (never the live one; the tests drop and make its tables):
   set `HEROIC_TEST_JDBC_URL` (for example `jdbc:mysql://127.0.0.1:3306/swordie_heroic_test_local`; the name must
   start with `swordie_heroic_test_`), `HEROIC_TEST_JDBC_USER` and `HEROIC_TEST_JDBC_PASSWORD`.
3. For the tests that read the item, skill and V Matrix dats, make those dats from `bin\test-wz` once (about half
   an hour): `mvn -DskipTests=false test -Pfull-dats -Dtest=FullTestDatsTest`. They go to `bin\full-dats\test-dat`;
   delete that folder to make them again after a WZ update.
4. Run the tests: `mvn -DskipTests=false test`, with `-Pfull-dats` to use the dats of step 3. Without `-Pfull-dats` the
   tests that need the dats skip.

## 6. Settings

Copy `server.properties.example` to `server.properties` to change the defaults: the game data folder
(`data.wzDir`), ports, and whether the web API needs HTTPS. Without it the defaults are used.

The connection settings and the packet filter that keep the game from crashing come with the source in
`resources/server.defaults.properties`. You don't need to copy them; anything you set in `server.properties`
wins over them.

By default, logging in and making accounts only work over https://, from the server PC itself, or from your own
network. If players connect from outside your network and you don't have HTTPS, set `web.requireHttps=false`
(passwords are then sent unencrypted).

A website on another machine can use the API's own HTTPS port (`web.httpsPort` with a certificate) and list its
server IP in `web.trustedProxies`; see `docs/web-api.md`.

### Where each setting lives

The launcher's Server pages only edit the places below. Without the launcher, change them directly.

| What | Where | Takes effect |
|---|---|---|
| Rates (EXP, drop, meso, NX, Spell Trace, Sol Erda, buffed channels), shared by every world | `server_rates` table: `name`, `value`; the launcher's Game page, Shared settings | next server start (the buffed channel ones within a minute) |
| Each world's game settings (spawn rate, slots, drops, QoL, play style...) | the launcher's Game page, World settings, one world at a time; kept in `world_feature_values` (with `world_feature_profiles` and the history in `world_feature_log`) | at once, or at the next start for the ones marked as needing a restart |
| The settings every world shares (autosave interval, daily reset time zone, idle connection limit, one transaction per character save) | `server_features` table: `name`, `value`; the launcher's Game page, Shared settings | next server start (the idle connection limit and the save setting at once); a new database starts on UTC, an existing one keeps its zone (Los Angeles if it never saved one) |
| Preset of an existing server's settings | `features.preset` in `server.properties` (`swordie_plus`, `gms_like`, `casual`, `heroic`): the first start after the per-world update copies the old settings into each world with it; after that it changes no world (it still fills the four shared settings that have no row) | that start |
| Ports, game data folder, HTTPS, backups, packet filter | `server.properties` (yours) over `resources\server.defaults.properties` | next server start |
| Worlds and channels (which worlds exist, their type, how many channels, open or closed) | the launcher's Game page, Worlds tab; kept in the `world_registry` table. `resources\world\*.properties` only seed the first start (see "The update to the world registry") | a launch, close or reopen and a new type or channel count at the next server start (the launcher can restart it); making, editing and deleting a world that isn't launched yet, at once |
| World select order | each world's `world_list_position` (Place in the world list), on the launcher's Game page, World settings, Server group (see "World select order and closed worlds" below) | the next time a player opens world select |
| Database connection | `database.properties` | next server start |

#### World select order and closed worlds

By default world select lists Heroic worlds first, then Interactive, then Seasonal, each in the official order. To
change it, give worlds a number in **Place in the world list** (`world_list_position`):

1. Open the launcher's Game page, World settings, and pick a world.
2. Set **Place in the world list** to 1 for the world you want at the top, 2 for the next, and so on. 0 leaves a world
   in its usual place.
3. Save. The new order shows the next time a player opens world select, no restart needed.

Worlds with a number come first in their group, lowest number first. A group's heading goes where its lowest number
is, so a group always stays under one heading: Bera at 1 and Kronos at 2 lists the Interactive worlds first, with Bera
on top. Worlds left on 0 come after the numbered ones of their group, and a group with no numbered world comes after
the others, in the usual order.

Without the launcher, the admin API takes the same setting: `PUT /api/admin/features?scope=world&worldId=1` with
`{"expectedRevision": 3, "values": {"world_list_position": "1"}}`.

To close a world, close it in the Worlds tab (or `POST /api/admin/settings/worlds/<id>/close`). After the next server
start it's gone from world select and nobody can log in to it. Its characters stay in the database as they are, and a
Quick Start or last played character there is skipped, so the client never gets sent into it. Open it again and
restart to bring it back. Closing waits for a restart because the world's channels and the players in them keep
running until then.

A rate or shared setting with no row in its table uses its default. A world always has a row for each of its settings:
a new world starts from the preset of its type (Interactive: GMS-like, Heroic: Heroic), and an existing server's worlds
start from what its shared settings played before the update (`docs\playstyle-settings.md`, "Each world's own
settings"). The defaults and the presets are in the code: `ServerRates.java` and `ServerFeatures.java`
(`src\main\java\net\swordie\ms\constants`).

Every time the server starts it writes, for the desktop Server Control app, the full list to `control\definitions.json`
and the values in effect to `control\features-active.json` (again after each settings save or reload). Both are
format version 2:

- `definitions.json`: each setting's key, `scope` (`server` or `world`), label, type, allowed range and whether it needs
  a restart, the rates and the presets; `server` names the shared settings and their defaults; `worlds` lists every
  world of the registry, open or not, by number (name, type, enabled: this start runs it) with the initial defaults
  that world was set up with. A world only accounts are in, never reopened, isn't listed.
- `features-active.json`: the rates, the shared settings (`server`: in effect and at the start), and for each
  world its revision, status (applied, pending a restart, waiting for a start, saved but not applied), its saved values,
  the values in effect and those it started with.
- A world setting's single `default`, and the top-level `values` and `atBoot` the first format had, are only written
  while exactly one world is listed (not launched and closed ones count), as that world's. With more worlds nothing
  describes one world's settings as the whole server's, so a reader of the first format finds no game values.

Look up the exact key names there. A build also writes `run\definitions-new.json`, which lists no worlds.

Examples:

```sql
-- EXP 10x, drop 3x
INSERT INTO server_rates (name, value) VALUES ('exp', 10), ('drop', 3)
    ON DUPLICATE KEY UPDATE value = VALUES(value);
-- autosave every 10 minutes (a setting every world shares)
INSERT INTO server_features (name, value) VALUES ('autosave_minutes', '10')
    ON DUPLICATE KEY UPDATE value = VALUES(value);
-- back to the default
DELETE FROM server_features WHERE name = 'autosave_minutes';
```

A world's game settings are changed on the launcher's Game page (or through the admin API it uses), which checks the
value, keeps the history and puts it in effect. A row put into `server_features` for a world setting changes no world.

These rows live in your database, so updates never reset them. More on the play style settings in
`docs\playstyle-settings.md`.

## 7. Start it

From the server folder (never from inside `bin`; it reads its scripts and settings from the current folder):

```
java -Xmx8g -jar bin\maplestory-1.77.3.jar
```

It's ready when it says `Finished loading server`.

A new server opens two worlds, both Heroic with 2 channels: **Challenger** (the Challenger-Heroic world, number 52)
and **Quanah** (number 40, where Challenger characters go in the season's World Leap). Bera, Aurora and Kronos are
there but not launched; open them in the launcher's Worlds tab if you want them.

## 8. Open the ports

| Port | What it's for |
|---|---|
| 8484 | Login |
| 13685, 13686 | Channels 1 and 2 of Challenger |
| 12485, 12486 | Channels 1 and 2 of Quanah |
| 3000 | Web API (launcher login, accounts) |

A channel listens on the login port + 100 x its world's number + the channel number (Challenger is 52, Quanah 40,
Bera 1, so Bera's channels are 8585 and up). More channels or another world means more ports. The launcher's Worlds
tab shows each world's exact ports when you create, edit or launch it: those are the ones to open.

Allow them through Windows Firewall. For players outside your network, forward the same ports on your router.

## 9. The admin account

The database setup makes one account: **admin** with the password **admin**. Change that password first:

1. Open the launcher and log in as admin. While the password is still `admin`, a yellow warning says so at the top.
2. Press **Change password** in the warning (or go to Settings > Account > Change password), enter `admin` and your
   new password twice, and save.

To make another account an admin (for example your own player account):

1. Create the account in the launcher (Create account on the sign-in screen), or let the player create it.
2. Log in to the launcher as an admin and open **People > Logins**. Search for the account and select it.
3. Set **Account type** to **Admin** and press **Save**. If they're in the game, they relog to get it there.

The same list sets the other account types (Player, Tester, Intern, GameMaster). Nobody can take admin away from the
account they're logged in with, so there's always at least one admin.

### Test characters for every class

For testing classes, a GM or admin login can get one character of every class, each at level 300 with every skill, the
5th and 6th job, the V Matrix and HEXA at their top levels, Hyper Stats spent and endgame gear (a Genesis weapon,
Eternal armor, the Pitched and Dawn Boss accessories, 22 stars and three Legendary lines, every Arcane and Sacred
Symbol at its maximum). It only works on the logins you list, so a live server's accounts can't be filled by mistake:

1. In `server.properties`, set `test.allClassesAccounts` to the login id(s), comma separated (People > Logins in the
   launcher shows the id), and restart the server.
2. In the game, on that login, type `!allclasses`. It makes the classes the account doesn't have yet on the world
   you're on, named `<prefix><class>` (default prefix `Test`, e.g. `TestDK`; a digit is added when a name is taken),
   and raises the login's character slots to fit them. `!allclasses kit [world] [name prefix]` picks the world and
   prefix.
3. Log in to each one: it becomes ready on its first login. `!testready [job id]` does the same for the character
   you're on (a beginner needs the job id, e.g. `!testready 112`).

For characters at a lower level instead, type `!allclasses <level>` or a Legion rank (`B`, `A`, `S`, `SS`, `SSS`), e.g.
`!allclasses S 0 Lgn`. Each one reaches that level along its job path on its first login, with its SP and AP left to
spend and no gear. `!allclasses x` lists the job advancement and Legion rank levels.

## 10. Players connecting

Players install the same v272 game and use the launcher from
[swordie-plus-launcher](https://gitlab.com/agentshawnx/swordie-plus-launcher-v271), version 0.8.1 or newer,
pointed at your server's address. It logs in through the web API on port 3000 and starts the game. The client hook
that sends the game to your server instead of Nexon's isn't part of either repo. Older launchers are for the first v272 build or the v271.5 game.

Players who also play on a 271.5 server: Steam only keeps one MapleStory, so once it's on 272.3 it isn't 271.5
anymore. They keep a separate copy of the 271.5 game for the 271.5 launcher (a copy of the folder made before Steam
updates, or **Get the server's build** in that launcher), and Steam's own folder stays on 272. The steps are in the
launcher's README, "Playing 271.5 and 272 side by side".

The game talks to the launcher on the player's own PC, on your ports moved up by 10000 (18484 for the login, 23685
for Challenger's channel 1, and so on), and the launcher passes everything on to your server's real ports. Nothing
needs setting up for that: there's no `plus.ini` to edit and nothing to open on the player's side. It asks the server
which ports are open and forwards each one, so every launched world works from another computer.

Log in as **admin** / **admin** first and change the password. GM commands: `!help` in game.

Players make their own account with **Create account** on the launcher's sign-in screen: a username of 4 to 20
letters, numbers or `_`, a password of 6 characters or more, and an email. The server also takes accounts without an
email; the email is only used to send a forgotten username or a password reset, and without one an admin resets the
password on **People > Logins**. Passwords are
stored as BCrypt hashes. One address can make 3 accounts an hour (`web.accountsPerHour`); `web.registration=false`
closes sign-ups, for example while you wipe.

## Servers in other languages

The game reads and draws its text in one Windows code page. The default, `windows-1252`, covers English and the other
Western languages. For a Chinese, Korean or Japanese server:

1. Set `text.codePage` in `server.properties` and restart: `GBK` (or `936`) for Simplified Chinese, `950` for
   Traditional Chinese, `949` for Korean, `932` for Japanese.
2. Players pick the same language under **Settings > Text language** in the launcher (Simplified Chinese, Traditional
   Chinese, Korean or Japanese). Everyone on the server needs the same one; with the wrong one, names and chat come out
   garbled.
3. Keep scripts and data files in UTF-8. The server turns text into the code page when it sends it.

Chat, character names, guild names and pet names can then use that language's letters. Name lengths count bytes, and a
Chinese, Korean or Japanese character takes 2, so a character name holds up to 6 of them. The database already stores
any language (utf8mb4). The client's own text (item names, quest text from the game data) stays as the client has it.

## Running in Docker

The repo has no Docker files, but the server runs fine in a container you build yourself (a Java 21 image running
`java -jar bin/maplestory-1.77.3.jar` from the server folder, plus a MySQL 8 container). Things to know:

- **Game data:** mount your own copy of the client's `Data` folder (step 2) read-only, and give the `dat` cache a
  volume so it isn't rebuilt on every start. Point the server at both with `SWORDIE_DATA_WZ_DIR` and
  `SWORDIE_DATA_DAT_DIR`.
- **Settings from the environment:** every `server.properties` key can be set as `SWORDIE_` plus the key in capitals,
  an underscore for each dot and each lower-to-upper case change: `SWORDIE_NET_LOGIN_PORT`,
  `SWORDIE_NET_WEB_API_PORT`, `SWORDIE_WEB_REQUIRE_HTTPS`. The database too, so you don't need a
  `database.properties`: `SWORDIE_DB_HOST`, `SWORDIE_DB_PORT`, `SWORDIE_DB_NAME`, `SWORDIE_DB_USERNAME`,
  `SWORDIE_DB_PASSWORD` (or the whole `SWORDIE_DB_URL`). A variable wins over the files. The server doesn't need to
  know its public address: the launcher is pointed at it (step 10).
- **A MySQL user of its own, not root.** Setting up the database needs no root rights, so make a user that only
  has the game database:

  ```
  CREATE DATABASE swordie272;
  CREATE USER 'swordie'@'%' IDENTIFIED BY 'a long password';
  GRANT ALL PRIVILEGES ON swordie272.* TO 'swordie'@'%';
  ```

  The official MySQL image makes both on its first start from `MYSQL_DATABASE`, `MYSQL_USER` and `MYSQL_PASSWORD`.
  Leave the database empty: the server's first start sets it up (step 3). Mounting `sql\init` at
  `/docker-entrypoint-initdb.d` works too, but then MySQL loads it before the server is up. Don't publish MySQL's
  port; the server reaches it over the container network.
- **Ports:** publish 8484 (login), 3000 (web API) and the channel ports (one per channel of every open world; the
  Worlds tab lists them, see step 8).
- **Player addresses:** sign-ups (`web.accountsPerHour`) and logins are limited per address. On Linux, run the
  server with host networking (`network_mode: host`) so it sees each player's real address. Docker Desktop on
  Windows and Mac puts every connection behind one internal address, so those limits see everyone as one player:
  raise them or turn them off there.
- **Backups:** the server's own backups need `mysqldump`, which a plain Java image doesn't have. Back up the MySQL
  data volume instead (or run `mysqldump` in the MySQL container on a schedule), and keep the copies off that disk.
- **Updates:** rebuild the image; `sql\migration` still runs by itself on start. The launcher's admin build and
  restart buttons don't work inside a container.

## Coming from v271.5

v272 is its own repository. Clone it into a new folder and copy your `database.properties` and `server.properties`
over. In `database.properties`, change the database name in `url` to `swordie272`: v272 gets its own database and
your 271.5 one stays as it is. Then:

- Copy the v272 game data into `wz` (step 2) and delete `dat`, since it was built from the v271.5 game.
- Your players need the v272.3 game and launcher 0.8.1 or newer (step 10).
- Your players can come along. Open `docs\transfer-from-271.html` in a browser: it copies the whole 271.5 database
  (every user, account and character) into the v272 one with `mysqldump`, `mysql` and `sql\transfer\from-271.sql`,
  which checks both databases first and stops if v272 already has players. It never changes your 271.5 database.
  Back up first (the page has the commands) and keep both servers stopped until it's done.
- On its next start v272 backs the copy up (see [Backups](#backups)) and runs the newer files in `sql\migration`;
  your worlds stay as they are in the Worlds tab (only a brand new database opens Challenger and Quanah). If you'd
  rather start the season fresh, skip the transfer, or see [Fresh start](#fresh-start).

## Updating

You never redo step 3. `sql\init` is only for a brand new database; after that the server applies anything new in
`sql\migration` by itself when it starts, and skips what it already ran. An update never replaces your database
with `sql\init`, even though that file changes: the server only reads it for a database with no tables.

**With git (easiest).** Clone once instead of downloading a zip:

```
git clone https://gitlab.com/agentshawnx/swordie-plus-v272.git
```

Git remembers where the code came from. To update, in the server folder:

```
git pull
mvn package
```

then start the server. `git pull` only brings in what changed. Your `database.properties`, `server.properties`,
`dat` and `bin` folders are ignored by git, so it never touches your settings. If you already have a zip copy,
clone into a new folder and copy those two `.properties` files (and `dat`, to skip rebuilding it) over.

**With a zip.** Download the new zip and unzip it over your server folder, overwriting everything. Don't delete
your two `.properties` files or `dat`. Then `mvn package` and start.

Delete `dat` only when the game data changes version (the update notes say so when it does).

**The update to per-world game settings** needs nothing more either: no SQL, no file edits, nothing to set again. Its
first start makes the world settings tables, gives each world (enabled or not) a copy of what the shared settings
played, checks it and commits it before anything opens. Rates aren't touched. If that fails, the start stops with the
reason and the next start tries again by itself. Start the live server with the update before any test server
(`test.readMostly`) that shares its database: a test server never sets the world settings up itself. What changes for
you is in `docs\playstyle-settings.md`, "Each world's own settings".

**The update to the world registry** needs no SQL and no file edits either. Worlds are now kept in the database
(`world_registry`) and managed from the launcher's Game page, **Worlds** tab: make a world, set it up, launch it, close
it, reopen it, and change its channel count. The first start after the update runs `V274_Auction_World.sql` and
`V275_World_Registry.sql`, then copies every file in `resources\world` into the registry, once, in the same transaction
as the world settings, before any world or port opens. Nothing changes for your players:

- A world whose file is enabled is open, with the type, name and channel count the file gave. Every other file is a
  world that isn't open.
- A disabled world that accounts are already in is imported as **Closed** (it was opened before), and one nobody
  has used as **Not launched**. A world that has characters but a disabled file is imported closed too, and the start
  says so (see the troubleshooting entries). Reopen it in the Worlds tab; the reopening happens at the next start.
- A world accounts are in with no file at all is imported closed, Interactive, with one channel. It shows in the
  Worlds tab only while it has characters, and its type stays editable until it is reopened.
- A world's name is the client's label for its number (Bera, Luna, Kronos, Solis, Challenger-Interactive, Yeti x Pink
  Bean, Challenger-Heroic), because the client ignores the name the server sends. A world the client has no button
  for (Aurora or Scania, for example) keeps running if it was open, but once closed it can't be launched or reopened:
  closing it is for good, so the Close dialog says so and asks twice, and the Worlds tab says why on its card.
- Rates, shared settings and every world's game settings are not touched. Auction listings get a world of their own
  (V274, taken from the listing's account) and each world loads only its own listings, guilds and alliances. Records
  that already cross worlds are counted in the log and left as they are.

After that first start the world files define nothing. They stay in the repository as the seed for a brand new
database. When a file differs from what was imported, or a new one appears, each start logs one line naming it and
applies nothing.

**A zip update first replaces `resources\world` with the shipped files** (Challenger and Quanah enabled; Bera, Aurora
and Kronos disabled), as
it always did, and the import can only copy what the files say at that start. A world whose file you had edited (to
open it, or to give it another type or channel count) would be imported as the shipped file says, and once a world
has characters its type can't be changed. So for this update only: **before you unzip it, copy your
`resources\world` folder somewhere else, and after unzipping copy it back over the shipped one, before the first
start.** If you forgot, the import's log line ("Imported from the world files") gives each world's type, channel count
and open state. A world imported closed with its characters is listed in the Worlds tab as Closed with a **Reopen**
button, unless the game client has no button for it (Scania, for example): that one can't be reopened. To undo the
import instead, stop the server, restore the `migration` backup that start made (see Backups), put your world files
back and start again. If a zip update comes after the import, it changes no world.

A test server that shares the live database (`test.readMostly`) never imports: it reads the registry and stops with
"Start the live server once with this update first" if the live server hasn't run the update. It saves nothing about
worlds, except that a first character made there still records that the world had one (that record stops the world
being deleted or having its type changed).

## Backups

The server backs up the database by itself: every 6 hours, and before a start runs new files from `sql\migration`.
Each backup is one zip in `backups\db` in the server folder, named after the database, the time and why it was made
(`timed` or `migration`). The newest 28 of each kind are kept. It uses MySQL's `mysqldump`, which it finds on PATH or
in `Program Files\MySQL`; if it says it found none, set `db.backup.mysqldump` in `server.properties` to MySQL's
`bin` folder. The interval, how many to keep and the folder are the `db.backup.*` settings in
`server.properties.example`.

Put the folder on another drive, or copy the zips somewhere else now and then: a backup on the same disk doesn't
help if the disk dies.

**Restoring one:**

1. Stop the server.
2. Right-click the zip, pick **Extract All**. You get one `.sql` file.
3. In Command Prompt (with MySQL's `bin` folder on PATH, see step 3):

   ```
   mysql -u root -p swordie272 < "C:\SwordiePlus\backups\db\swordie272-20261105-180000-timed.sql"
   ```

   Use your database name and the file you extracted. It replaces every table with the one in the backup.
   To look at a backup without touching the live database, restore it into a new one instead
   (`mysql -u root -p -e "create database swordie272_old"`, then the same command with `swordie272_old`).
4. Start the server.

## Fresh start

To wipe the server and start over (a new season, or after testing). Your `.properties` files and the `dat`
folder stay as they are:

1. Stop the server and make sure nobody is on.
2. Back up the database by hand and keep the file somewhere safe:

   ```
   mysqldump -u root -p --single-transaction swordie272 > before-wipe.sql
   ```

3. Drop the database and make it again empty; the next start sets it up, as in step 3:

   ```
   mysql -u root -p -e "drop database swordie272; create database swordie272"
   ```

   This removes every account and character. You're back to the single **admin** / **admin** account, so change
   its password again (step 9).
4. Rates, the shared settings and each world's game settings are in the database too (`server_rates`,
   `server_features`, and `world_feature_profiles`, `world_feature_values`, `world_feature_log`). A database made again
   from `sql\init` is a new server: 1x base EXP (levels 1-9 too), drop and meso, and each world from its type's
   preset. If you changed them, set them again, or restore just those tables from your backup. The worlds you made
   in the Worlds tab are in the database too (`world_registry`): a database made again starts with the world files
   (Challenger and Quanah open, Bera, Aurora and Kronos not launched), and the first start imports them.
5. Start the server, log in, make a character and check that it saves (log out and back in).

## If something goes wrong

- **"Missing database.properties"**: step 4 wasn't done, or the server wasn't started from the server folder.
  In IntelliJ, open Run > Edit Configurations and set the Working directory to the server folder (the one with
  pom.xml), not the folder above it.
- **"'mvn' is not recognized"** (or `java` or `mysql`): add the program's `bin` folder to your PATH and open a new
  command prompt.
- **"package org.apache.logging.log4j does not exist"** (or other missing packages when building): the code was
  compiled without its libraries. Build with Maven (`mvn package` in the server folder), not by compiling the files
  directly. In IntelliJ, right-click `pom.xml`, pick **Add as Maven Project** and wait for it to finish loading before
  you build. If it still fails, run `mvn -U package` with a working internet connection and look at the lines above
  the error for "Could not resolve" or "Could not transfer".
- **Can't connect to MySQL**: check the password in `database.properties` and that the MySQL service is running.
- **"For your security, use the secure (https://) address"**: see step 6.
- **Players can't connect from outside**: check the firewall and router ports, and that they use your public IP.
- **The first start takes forever**: that's the `dat` folder being built. Let it finish.
- **"Stopped Server start: Each world and its game settings are kept in tables this database doesn't have yet (...)"**:
  the migrations didn't make the tables the message lists. With `db.migrateOnStart=false`, start once with it `true`
  (or run `sql\migration\V273_World_Feature_Profiles.sql` for the settings tables, `V275_World_Registry.sql` for
  `world_registry`, `world_registry_import` and `world_registry_files`); otherwise check that the file is there and what
  `migration_history` says about it.
- **"Stopped Server start: Setting up the world settings failed and was rolled back: ..."**: nothing was changed and no
  port opened. Fix what the rest of the message says (usually the database connection) and start again; the copy runs
  again by itself.
- **"Stopped Server start: World N (...) isn't one the game settings were made ready to run for this start, so no world
  was made: start the server again."**: the registry changed between the settings being made ready and the worlds being
  built (a second server process, or a hand edit of `world_registry`, during the start). Nothing was lost; start
  again.
- **"Setting up the world settings failed and was rolled back: World N (...) is in the world registry, but the game has
  no world with that number, so no world was made."**: a registry record has a world number this build doesn't know
  (a row written by hand, or by a newer build). Nothing was changed and no port opened. Fix or remove that record in
  `world_registry` (or restore the database from a backup) and start again.
- **"Setting up the world settings failed and was rolled back: Can't list the world files in ..."**: only the first
  start after the update reads the world files, and it couldn't find or open the `resources\world` folder (the server
  was started from the wrong folder, or the folder was deleted). Put the folder back (the shipped one has Challenger,
  Quanah, Bera, Aurora and Kronos) and start from the server folder. Later starts only warn about it (see the next entries).
- **"Setting up the world settings failed and was rolled back: <path to a world file>: world.id is missing."** (or
  "Invalid world.id ...", "Invalid world.type ...", "Invalid world.maxChannels ...", "world.name is N characters
  long ...") or **"World N is configured twice, in <file> and <file>; keep one of them."**: the first start after the
  update found a world file it can't read (a missing or invalid `world.id`, `world.type` or, for an enabled world,
  `world.maxChannels`, or a `world.name` longer than 255 characters) or two files for one world. Nothing was
  imported. Fix the file named, or delete the extra one, and start again.
- **"Setting up the world settings failed and was rolled back: The world registry already has world(s) [...], but the
  world files were never imported into it"**: `world_registry` has rows but its import is not marked done (a restore
  of half a database). Restore a backup taken before it, or empty `world_registry`, and start again.
- **"[World registry] Imported from the world files: world N (name) type, X channel(s), open; ... From now on the
  worlds are managed from the launcher, not the world files."**: not a problem: the first start after the update,
  saying what it copied. Check each world's type, channel count and open state against what you had: once a world
  has characters its type can't change.
- **"[World registry] World N (name) has X character(s) but its world file is disabled: imported closed. Reopen it from
  the launcher's Worlds tab to play it."**: the world's file said disabled at the import (often because a zip update
  replaced it with the shipped one). Nothing is lost: open the Worlds tab, press Reopen on that world and restart. A
  world the game client has no button for can't be reopened (the tab says why); see "A zip update" above.
- **"[World registry] World N has accounts and X character(s) but no world file: imported closed, interactive, with 1
  channel. Its type stays editable in the launcher's Worlds tab until it is reopened."**: accounts are in a world no file
  describes, so the import couldn't know its type or channels. The Worlds tab shows it (while it has characters) with
  its character count. If it was Heroic, change its type there before reopening; set its channels too. A world the
  game client has no button for can't be reopened (the tab says why).
- **"[World registry] World file(s) [...] in ... differ from what was imported or are new: nothing in them was applied.
  Worlds are managed from the launcher's Worlds tab now, not the world files."**: a world file was changed, added or
  put back by an update after the import. Nothing was applied, and it is logged on every start until the files match
  what was imported. Change worlds in the Worlds tab.
- **"[World registry] The world files in ... couldn't be checked against what was imported (...); the worlds come from
  the registry, so the start goes on."**: the folder couldn't be read after the import. Harmless; the worlds come from
  the database.
- **"[World registry] World N (name) stays heroic: the change to interactive was dropped because a character was made
  there."** (or the other way round): a type change saved for a running world was waiting for this start, and a
  character was made on the world first, so the type is locked for good. The Worlds tab shows the same line.
  **"[World registry] World N (name) is interactive now, with its type's preset as its game settings."** says the
  change was applied (the world's game settings went back to the new type's preset).
- **"[World registry] Couldn't record that world(s) [...] opened; the next start records it."**: the worlds are up, but
  the database refused the note of their first opening. They play as usual; the next start writes the note. Check the
  database connection.
- **"[World registry] World N's change was saved (revision R), but this start's world settings couldn't follow it; the
  next start reads it from the registry."**: a Worlds-tab change went into the database, but the running server's
  settings didn't pick it up. Restart; nothing was lost.
- **"[Worlds] <name> (N) leaves out records of another world, kept as they are: {guild members in another world=X,
  alliance guilds in another world=Y, purchases waiting for a buyer in another world=Z}"**: an older server that ran two
  worlds left guild members, alliance guilds or auction purchases that point across worlds. Each world now loads only
  its own, so the other world's records play as if absent there. Nothing was changed or deleted; cleaning up is yours.
- **"[Worlds] No running world loads these records (no world, or a world that isn't running), kept as they are:
  {auction listings=X, guilds=Y}"**: listings or guilds belong to a world that isn't open (a closed world, or rows with
  no world). They load again when that world is reopened; nothing was deleted.
- **"Start the live server once with this update first, then start this test server again."**: a test server
  (`test.readMostly`) found the shared database without the tables each world and its settings are kept in, with the
  world files not imported into the registry yet, or without a world it lists. Start the live server with this update,
  then the test server.
- **The launcher says "a world-aware launcher is required"** ("This server has N worlds in its registry"): the server
  has more than one world and the launcher is older than the per-world settings. Update the launcher to 0.7.0 or
  newer, the first one for the v272 game.
- **A player on another computer sees a world but can't enter a channel**: the ports of that world aren't forwarded to
  the server (router or firewall), or the player's launcher is older than 0.7.0. Compare the ports in the Worlds tab
  with your forwarding. The launcher's Play page names a world whose port is taken on the player's PC.
