# Web API for websites

The web API listens on port 3000 (`net.webApiPort`), routes under `/api`. Logged-in calls send the token from
`POST /api/login` in the `Authorization` header.

## Routes a website uses

| Route | Needs | Notes |
| --- | --- | --- |
| `POST /api/login` | nothing, but see "Passwords and HTTPS" | `{"username", "password"}`; returns the token. Admin accounts log in here too. |
| `POST /api/users` | nothing, but see "Passwords and HTTPS" | Sign-up: `{"username", "password", "email"}`. Limited per address by `web.accountsPerHour`. |
| `GET /api/users/{id}` | token of that user | |
| `GET /api/users/{id}/characters` | token of that user, or of an Admin | That login's characters, below. Anyone else gets 403. |
| `PUT /api/users/{id}/password` | token of that user | |
| `GET /api/users/{id}/balance` | token of that user, or of an Admin | Maple Points and NX per world, below. |
| `PUT /api/users/{id}/email` | token of that user, see "Passwords and HTTPS" | `{"email", "currentPassword"}`, below. |
| `PUT /api/users/{id}/characters/{charId}/name` | token of that user, or of an Admin | Rename, below. |
| `PUT /api/users/{id}/characters/{charId}/ranking-hidden` | token of that user, or of an Admin | `{"hidden": true}`, below. |
| `GET /api/public/overview` | nothing | Server name, rates (EXP, drop, meso), totals. Rates are here, not in `/public/features`. |
| `GET /api/public/news` | nothing | `{"news": [{"date", "title", "text"}], "knownIssues": [{"title", "text"}], "slides": [...]}`. News text is plain text, not HTML. |
| `GET /api/public/features`, `/totals`, `/online`, `/classes`, `/firstclears` | nothing | |
| `GET /api/public/rankings/level`, `/fame`, `/rebirths`, `/stats`, `/guilds` | nothing | Rows of `/level`, `/fame` and `/rebirths` carry a `look`, below. |
| `GET /api/public/character/{name}` | nothing | Limited to 60 lookups per address per minute. Carries a `look`. |
| `GET /api/userinfo/{name}` | token of a GM or Admin account | `?byCharname=true` looks the name up as a character. Not a public route. |
| `/api/admin/...` | token of an account with account type Admin | Every admin route. |
| `POST /api/service/rewards` | `X-Service-Key` header (`web.serviceKey`) | Maple Points or NX Credit for a login, below. |

There is no `GET /api/admin/news`: read the news with `GET /api/public/news`. `PUT /api/admin/news` saves it
(`{"news": [...], "knownIssues": [...], "slides": [...]}`, any of the three).

### A login's characters

`GET /api/users/{id}/characters` lists the characters of login `{id}`. It needs that login's own token, or the token of
an Admin account; any other token gets 403. Online characters show their live values.

```json
[{"id": 41, "name": "Example", "level": 213, "job": 112, "className": "Hero", "classGroup": "Explorers",
  "worldId": 0, "world": "Scania", "fame": 12, "mesos": 1500000, "online": false, "map": 100000000,
  "look": {...}}]
```

`world` is null when that world isn't running. `look` is null if the character has no saved look. `rankingHidden` is
the flag below.

### Balance

`GET /api/users/{id}/balance` answers the login's own token or an Admin's (anyone else 403). While the player is online
the values are the live ones.

```json
{"maplePoints": 1200, "worlds": [{"worldId": 0, "world": "Scania", "nxPrepaid": 0, "nxCredit": 15000}],
 "online": false}
```

Maple Points belong to the login; NX Prepaid and NX Credit are kept per world account (one per world the login has a
character in). `world` is null when that world isn't running.

### Own email

`PUT /api/users/{id}/email` with `{"email": "new@example.com", "currentPassword": "..."}` and the login's own token (an
Admin uses `PUT /api/admin/users/{id}/email`). It carries a password, so it follows the same HTTPS rule as the password
change ("Website on another machine"). The email gets the sign-up checks.

- 200 `{"message": "Email changed.", "email": "new@example.com"}`
- 400 invalid email; 403 wrong or missing `currentPassword`, or another login's token; 409 another login has that email.

### Renaming a character

`PUT /api/users/{id}/characters/{charId}/name` with `{"name": "NewName"}`, from the owner's token or an Admin's.

- The game's name rules: 4-13 letters or numbers, no blocked words, not used by any other character (case does not
  matter). Changing only the case of the own name is allowed.
- The login must be offline (in no world and not at character select): 409 otherwise. Kick first with
  `POST /api/admin/users/{id}/disconnect` if needed.
- One rename per character every `web.renameCooldownDays` days (default 30): 409 with the date of the next one.
- `web.renameCostMaplePoints` (default 0) Maple Points are taken from the login in the same database transaction as the
  rename, so a refused or failed rename never charges; not enough points is 409.
- The rules are the same with an Admin token. An Admin's free rename is `PUT /api/admin/characters/{id}` with `name`.

```json
{"id": 41, "oldName": "OldName", "name": "NewName", "maplePointsCharged": 0,
 "nextRenameFrom": "2026-12-11T17:30:00Z"}
```

Errors: 400 bad name or the same name, 403 not your account, 404 the character isn't on that login, 409 online, taken,
cooldown or not enough Maple Points.

### Hiding a character from the rankings

`PUT /api/users/{id}/characters/{charId}/ranking-hidden` with `{"hidden": true}` (or `false`), from the owner's token or
an Admin's; it works while the player is online. A hidden character is left out of every ranking, the class counts and
the highest level in `/api/public/totals`, and `GET /api/public/character/{name}` answers 404 for it. It still shows in
`/api/public/online` while playing. Answer: `{"id": 41, "rankingHidden": true}`; 400 when `hidden` isn't true or false,
404 when the character isn't on that login.

### Looks

Characters in `/api/users/{id}/characters`, the `/level`, `/fame` and `/rebirths` ranking rows and
`/api/public/character/{name}` have a `look`: the ids a website needs to draw the character, as the game shows it.

```json
{"gender": 0, "skin": 0, "face": 20000, "faceMix": null, "hair": 30000, "hairMix": {"color": 3, "percent": 50},
 "job": 112, "equips": {"1": 1005000, "5": 1052075, "11": 1702000}, "weapon": 1302000, "cashWeapon": 1702000,
 "elfEars": false, "faceMark": 0}
```

- `equips` maps the body slot (1 hat, 2 face accessory, 3 eye accessory, 4 earrings, 5 top or overall, 6 bottom,
  7 shoes, 8 gloves, 9 cape, 10 shield or secondary, 11 weapon, ...) to the item id the game draws there: a cash item
  covers the normal one, and a cash weapon covers the weapon.
- `weapon` is the normal weapon, `cashWeapon` the cash weapon on top of it (0 = none).
- `hairMix` and `faceMix` are the mix dye (second colour and its percent), or null.
- `job` picks the body (Demon, Xenon and so on); `faceMark` is a Demon's or Xenon's face mark item (0 = none).

### Service routes (a website's own server)

`/api/service/...` is for a website's server, for work no player or admin is logged in for, such as vote rewards. It
takes one header, `X-Service-Key`, with the value of `web.serviceKey` from server.properties:

- `web.serviceKey` empty or missing: every service route answers 404.
- A missing or wrong key: 403 `{"err_msg": "Invalid service key."}`.
- The key only works on `/api/service/...`; as a login token anywhere else it is refused. Login tokens, even an Admin's,
  don't open service routes.

Pick a long random key and keep it on the website's server: never put it in a page a browser loads. Send it over HTTPS
(`web.httpsPort` or a proxy, above) unless the website runs on the same machine or network. The key is never logged.

`POST /api/service/rewards` gives Maple Points or NX Credit to a login:

```json
{"accountId": 12, "type": "nxCredit", "amount": 5000, "reason": "Vote on example site", "idempotencyKey": "vote-8842",
 "worldId": 0}
```

- `accountId`: the login's id (the `id` of `/api/users/{id}` and of the login answer).
- `type`: `maplePoints` (the login's Maple Points) or `nxCredit` (NX Credit, kept per world). Both are what the Cash
  Shop spends.
- `amount`: a whole number from 1 to `web.rewardMaxAmount` (default 100000).
- `reason`: required, up to 255 characters. `idempotencyKey`: required, up to 128 characters, one per reward.
- `worldId`: only for `nxCredit`, and only needed when the login has characters in more than one world.

The answer, 200:

```json
{"duplicate": false, "idempotencyKey": "vote-8842", "accountId": 12, "type": "nxCredit", "amount": 5000,
 "worldId": 0, "reason": "Vote on example site", "time": "2026-11-11T17:30:00.123Z"}
```

The reward is stored under its `idempotencyKey` before it is paid, so a call can be retried safely: the same key with
the same body answers 200 with the first answer and `"duplicate": true`, and pays nothing. The same key with a
different body answers 409. When the player is online the live balance changes too (the Cash Shop shows it at once),
so their next save keeps it. Other answers: 400 for a missing or wrong field (the message names it), 404 for an
unknown `accountId`, 409 when the balance can't take that much more. Every reward is written to the server log.

| Setting | Default | |
| --- | --- | --- |
| `web.serviceKey` | empty (off) | The `X-Service-Key` value. |
| `web.rewardMaxAmount` | `100000` | The most one reward call may give. |
| `web.renameCooldownDays` | `30` | Days between two renames of one character (0 = none). |
| `web.renameCostMaplePoints` | `0` | Maple Points a player rename costs (0 = free). |
| `web.giveMaxQuantity` | `9999` | The most of a stackable item one admin give hands out. |

### Admin routes

`/api/admin` is reachable from any machine, for any account with account type Admin. It has no address restriction, so
an admin login from your website works the same as a player login: `POST /api/login` with the Admin account, then the
token in the `Authorization` header. Keep that login on HTTPS (below).

Every admin route answers 400 without a token, 403 for a token of a non-Admin account (GameMaster included) and never
accepts `X-Service-Key`. Each change writes an `[Admin]` line with the admin's login name to the server log.

#### Logins

| Route | Body | Answer |
| --- | --- | --- |
| `POST /api/admin/users/{id}/disconnect` | none | `{"message", "wasOnline": true, "online": false}` |
| `PUT /api/admin/users/{id}/balance` | `{"type", "mode", "amount", "reason", "worldId"}` | `{"change": {...}, "balance": {...}}` |
| `PUT /api/admin/users/{id}/email` | `{"email": "new@example.com"}` | `{"message"}` |
| `PUT /api/admin/users/{id}/ban` | `{"days": 7, "reason": "..."}` | `{"message", "disconnected": true}` |

Disconnect saves the login's character, closes the game connection the way the game's own logout does, and waits up to
10 seconds for the logout save. `online: true` in the answer means it is still closing: try the next call (an edit) a
moment later. A login that isn't online answers 200 with `wasOnline: false`. A ban now disconnects the login too when
it is online.

Balance edit: `type` is `maplePoints`, `nxCredit` or `nxPrepaid`; `mode` is `set` (`amount` 0 to 2147483647) or `add`
(`amount` -2147483647 to 2147483647); `reason` is required (up to 255 characters, written to the log); `worldId` picks
the world account for NX and is needed when the login has characters in more than one world. While the player is
online the live balance changes too (the Cash Shop shows it at once), so their next save keeps it.

```json
{"change": {"type": "nxCredit", "worldId": 0, "before": 15000, "after": 20000, "capped": false},
 "balance": {"maplePoints": 1200, "worlds": [{"worldId": 0, "world": "Scania", "nxPrepaid": 0, "nxCredit": 20000}],
             "online": true}}
```

A result below 0 is refused with 409 and nothing changes; a result above 2147483647 is set to 2147483647 with
`"capped": true`. Other answers: 400 for a bad field or a missing `worldId`, 404 for an unknown login.

Email edit: the sign-up checks, 400 invalid, 409 used by another login. The address isn't written to the log.

#### Characters

| Route | Answer |
| --- | --- |
| `GET /api/admin/characters?q=&page=1&size=50` | `{"total", "page", "size", "characters": [{"id", "name", "level", "job", "className", "userId", "login", "worldId", "online"}]}` |
| `GET /api/admin/characters/{id}` | one character, below |
| `PUT /api/admin/characters/{id}` | `{"message", "changed": ["level", ...]}` |
| `DELETE /api/admin/characters/{id}` | `{"message", "id"}` |
| `GET /api/admin/characters/{id}/inventory` | `{"id", "online", "inventories": {...}}` |
| `POST /api/admin/characters/{id}/inventory` | `{"itemId", "quantity", "inventory", "slot", "expires", "online"}` |
| `DELETE /api/admin/characters/{id}/inventory/{inventory}/{slot}?quantity=` | `{"itemId", "inventory", "slot", "removed", "left", "online"}` |
| `DELETE /api/admin/characters/{id}/inventory?itemId=&quantity=` | the same |

Search: `q` matches a character id or part of a name (empty lists all), highest level first; `size` is 1-100.

`GET /api/admin/characters/{id}` (live values while online, so it can fill an edit form):

```json
{"id": 41, "name": "Example", "userId": 12, "worldId": 0, "world": "Scania", "online": false, "level": 213, "job": 112,
 "className": "Hero", "exp": 123456, "str": 999, "dex": 4, "int": 4, "luk": 4, "hp": 50000, "maxHp": 50000, "mp": 5000,
 "maxMp": 5000, "ap": 0, "sp": 0, "extendSp": 3, "fame": 12, "meso": 1500000, "map": 100000000, "gender": 0, "skin": 0,
 "hair": 30000, "face": 20000, "rankingHidden": false, "lastRename": null, "look": {...}}
```

`PUT /api/admin/characters/{id}` changes a character that is not playing: any of `level`, `job`, `map`, `str`,
`dex`, `int`, `luk`, `hp`, `mp`, `ap`, `sp`, `meso`, `name`, `fame`, `skin`, `hair` and `face`. Values are checked
against the game (maximum level, maximum mesos, existing job and map ids, free valid name, fame -32768 to 32767, skin 0
to 13, hair and face ids the game has); one bad value changes nothing. When the character's login is online it answers
409 and changes nothing: disconnect first. An admin rename has no cooldown or cost.

`DELETE /api/admin/characters/{id}` deletes a character whose login is offline, through the game's own delete: a guild
master of a guild with other members is refused (409); anyone else leaves their guild first. 404 for an unknown id.

Inventories: `equipped`, `equip`, `consume`, `install`, `etc`, `cash` and `dec`, each `{"slots", "items": [...]}`:

```json
{"slot": 3, "itemId": 1302000, "quantity": 1, "cash": false, "expires": null,
 "equip": {"str": 5, "dex": 0, "int": 0, "luk": 0, "maxHp": 0, "maxMp": 0, "attack": 17, "magicAttack": 0,
           "starForce": 0, "upgradeSlots": 7, "potentialGrade": 0, "bonusPotentialGrade": 0}}
```

`equip` is only on equipment. `expires` is the local date and time, or null for no expiry.

Give: `{"itemId": 2000000, "quantity": 100, "expireDays": 7}` (`quantity` default 1, `expireDays` optional, 1-3650).
The item must exist in the game data; a stackable item may be given up to `web.giveMaxQuantity` (default 9999) at a
time, anything else 1. Online, the item goes straight into the inventory through the game's own add (the player sees
it); offline, it is written to the inventory in the database. 409 when there is no room, or when the login is online
on another character. Remove takes the whole stack unless `quantity` is given; worn items (`equipped`) can't be
removed here. 404 when the slot is empty or the character has no such item.

## Website on another machine

By default the API only accepts passwords over `https://`, from the server PC itself, or from your own network
(`web.requireHttps`, `web.allowHttpFromLan`). A website on shared hosting calls the API from another address, and the
API then sees the website's address for every player. To fix both:

1. Put the website's server IP (or a CIDR range) in `web.trustedProxies`, for example
   `web.trustedProxies=203.0.113.7`. The address in a listed caller's `X-Forwarded-For` header is the player's address for the
   sign-up limit, the failed-login limit and the logs. Have the website send both headers with the player's own IP.
   Requests from addresses that are not listed are not affected: their headers are ignored.
2. Keep the connection from the website to the API encrypted. Either:
   - use the API's own HTTPS port: set `web.httpsPort` and a certificate (`web.httpsKeystore` and
     `web.httpsKeystorePassword` for a PKCS12 file, or `web.httpsCert` and `web.httpsKey` for PEM files with an
     unencrypted PKCS8 key). The website then calls `https://<server>:<web.httpsPort>/api`; requests there always count
     as secure. A bad or missing certificate is logged once and the plain port keeps running; or
   - put a reverse proxy with a certificate in front (nginx, Cloudflare Tunnel) on the game machine or its local
     network and list the proxy's address. `X-Forwarded-Proto: https` only counts from such a proxy; a website out on
     the internet has to call the HTTPS port, since a plain HTTP call would carry the password unencrypted.

Setting `web.requireHttps=false` also makes it work, but then passwords travel unencrypted between the website and the
server. Only do that on a private network.

| Setting | Default | |
| --- | --- | --- |
| `web.trustedProxies` | empty | Comma separated IPs and CIDR ranges of websites and proxies. |
| `web.httpsPort` | `0` (off) | Port of the built-in HTTPS listener. |
| `web.httpsKeystore`, `web.httpsKeystorePassword` | empty | PKCS12 keystore and its password. |
| `web.httpsCert`, `web.httpsKey` | empty | PEM certificate chain and unencrypted PKCS8 key (`BEGIN PRIVATE KEY`). |
| `web.trustForwardedFor` | `false` | Only for a proxy on the server PC itself. |
