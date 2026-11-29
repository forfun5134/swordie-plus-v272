# Operation Ultima + IBP weekly pass — design sketch

Status: first pass, 2026-11-22. Owner: this session. Branch `feature/ultima-event`, worktree
`E:\272 test server\wt-ultima` (the main checkout is being used by another session).

## 1. What the client actually needs

The four Ultima windows are plain client windows opened with `OPEN_UI` + a 4-byte id. They draw
every number from quest records the server sends; there is no Ultima-specific packet in the
capture. The claims are server-authoritative: the client sends `UI_BUTTON_REQUEST (ui, button)`
and the server decides, grants, and rewrites the records the window reads.

Capture evidence (`gms-1122-ultima-272`, 2026-11-22 21:42–21:58):

| Time | Packet | Meaning |
|---|---|---|
| 21:47:01.616 | `0x04FE` 1794, `0x04FE` 1795 | one opcode, ui ids |
| 21:47:01.616 | `0x04FF` 1796, `0x04FF` 1797 | the other opcode, ui ids |
| 21:49:20.321 | `0x04FE` 1794+1796, `0x04FF` 1795+1797 | the same two opcodes again |
| 21:45:19 | `0x04FF` 1663 + 140145, `0x04FE` 1346 | Burning windows: 0x04FF opens, 0x04FE closes |
| 21:53:05 | `0x09AF` npc 9063985 `202606BossCoin` | Bounty Coin shop, 24 rows |
| 21:53:42 | `0x09AF` npc 9063978 `202606EventShop` | Meso shop, 23 rows |
| 21:54:33 | `0x09AF` npc 9063980 `202606EventShop` | Alliance Credit shop, 30 rows |
| 21:48:03 / 21:48:51 | `0x00B5` record 600527, 600528 | coupon count, supply claims |
| 21:48:03 / 21:48:51 | `0x0096` item 2450163 / 2638457 | the two claimed coupons |

**Settled in game 2026-11-22:** `!openui 1794` opens the Ultima Report on our client, so
`OutHeader.OPEN_UI` (1278) is right and the capture's label pair is a viewer naming artifact.

**Window ids, confirmed by the operator and by `UI.wz/UIMake.img`:** 1794 Ultima Report
(`UIWindowEvent3.img/2606UltimaStepUp`), 1795 Supply Report (`2606UltimaStepUpReward`), 1796
Training Report (`2606UltimaSkill`), 1797 Ultima Archive (`2606UltimaArchive`). 1795/1796/1797
carry `parentUINum 1794`, so they only exist while 1794 is up; every sub-window open sends 1794
first.

## 1b. The window contract (from the client's own UI data)

| Window | Button | What it does |
|---|---|---|
| 1794 | 2000 `attendPass` | Supply Pass Use (helpBox: once per missed completion last week) |
| 1794 | 2001 `attendDesc` | open the Supply Report |
| 1794 | 2002 `skillPass` | Defense Pass Use |
| 1794 | 2003 `skillDesc` | open the Training Report |
| 1794 | 2004 `coinShop` | Alliance Credit Shop (npc 9063980) |
| 1794 | 2005 `mesoShop` | Meso Shop (npc 9063978) |
| 1794 | 2007 `archiveDesc` | open the Ultima Archive |
| 1794 | 2008 `story` | Enter Ultimapolis (story) |
| 1795 | 1001..1060 | claim supply ladder step 1..60 |
| 1795 | 2000 `getExpCoupon` | claim stored 3x EXP coupons |
| 1795 | 2001 `rewardAll` | claim all supplies |
| 1796 | 1002 `attend` | claim the defense mission completion |
| 1796 | 1003 `reset` | reset all training |
| 1796 | 1004 `buySp1` | buy a Combat Training Card (1,000 Maple Points) |
| 1796 | 1005 `buySp2` | buy a Special Training Card |
| 1796 | 6800..6816 | train skill 0..16 |
| 1797 | 2000..2011 | claim archive milestone 1..12 |
| 1797 | 4000..4011 | already claimed |
| 1797 | 3000..3011 | locked (helpBox names the views needed) |

The labels name the records the client reads:

| Label | Reads |
|---|---|
| `attendPass` | `600526:aPass` (supply passes left) |
| `skillPass` | `600531:wPass` (defense passes left) |
| `eventCoin` | `600534:point` (Alliance Credits) |
| `archiveViewCnt` | `600530:viewCnt` (archive views, 0/12) |
| `point1` / `point2` | `506005:sp1` / `506005:sp2` (training cards) |
| skill levels | `506005` keys `0`..`16` |

The 60 supply rewards and their counts come from the window's itemslots (authoritative item
ids), written to `resources/data/ultima-supplies-272.tsv`.

Training Report, read from `2606UltimaSkill`'s labels, conditions and `skill/data`:

| What | Record and key |
|---|---|
| Defence Mission kills (label `mCnt`) | quest `600532` progress, key `m0`, cap 10,000 (Quest.wz Check: mob 9101025 x 10000) |
| Completions claimed this week | `600531:wCnt` (the claim button shows while `m0 >= 2000*(wCnt+1)`) |
| Defence passes | `600531:wPass` (1794's Use button) |
| Card counts | `506005:sp1` (Combat), `506005:sp2` (Special) |
| Skill levels | `506005` keys `0`..`16`, max level 6 (`skill/data maxSkillLevel`) |
| Claim payout | 800 Alliance Credits (`600534:point`) + 5 x 4037494 + 5 x 4037495 (1794's itemslots 100-102) |

The two card kinds split the rows: `label:point1` sits above skill rows 1-2 (slots 0-10, Combat),
`label:point2` above row 3 (slots 11-16, Special). `600533` `sparePass1`/`sparePass2` gates the buy
buttons; nothing else writes it, so it starts at 1.

## The check-in rule (answered by the 2026-11-23 capture)

At 21:46:16.958 the server wrote, in one burst:

```
600528  '1=2;2=2;3=2;4=1'                 step 4 becomes claimable
600527  'coupon=10;couponMax=9;day=3'
600527  'coupon=10;couponMax=12;day=3'    couponMax +3
600527  'coupon=10;couponMax=12;day=4'    day +1
```

So one check-in is exactly three writes: `day` +1 (1..5 a week), `couponMax = 3 x day`, and the
next unclaimed ladder step to `1`. `coupon` does not move on a check-in; the stored coupons come
from claiming a step (3 each). The 2026-11-22 capture agrees (`day=3`, `couponMax=9`, steps 1-3
claimed). The ladder is 5 steps x 12 weeks = 60.





**Settled:** `OPEN_UI` is 1278 and it does open windows on our client (operator check, 2026-11-22:
`!openui 1794` showed the Ultima Report). The capture's 0x04FE/0x04FF pair is a viewer naming
artifact, not an off-by-one in our header.

## 2. State model

Docs say Ultima Report progress is shared across the account; quest records are per character.
So, following `ChallengerMissions` (the existing precedent):

- **Truth:** `coin_rewards` through `AccountLedger` (kind `ultima`, key per feature, period =
  event or week). One writer: the module that owns the counter.
- **Projection:** quest records the client reads, rewritten whenever the truth changes and at
  login/channel sync. Records are never the source of truth.

Records seen in the capture:

| Record | Keys seen | Owns |
|---|---|---|
| 600527 | `coupon=9;couponMax=9;day=3` | stored 3x EXP coupons (claim any amount, max 9) |
| 600528 | `1=1..2` for levels 1–35 | supply ladder claim state (1 = claimable, 2 = claimed) |
| 600529 | same for levels 36–60 | supply ladder second page |
| 600550 | `start=1;start2=1` | Training Report opened/started |
| 600552 | `usedEtr, missionCnt=2, missionDone=0, core=0, start=1` | Etherion Relics |
| 103122 | `lvRwdToggle=0` | relic level reward toggle |
| 103101 | `rMap=450001005;s=1` | story quest / FOB map |

The capture never shows a record carrying `0/10000` or `0/12`, because the player had 0. The
defence counter and the archive count therefore get keys chosen to match GMS once a capture with
non-zero values exists; until then the window shows zero, which is correct for a fresh event.

## 3. Modules

Package `net.swordie.ms.client.character.ultima`, one owner per surface:

| Class | Owns |
|---|---|
| `UltimaEvent` | period/eligibility, window ids, story quest 103101, FOB warp, record sync at login |
| `UltimaReport` | supply ladder (60), weekly supplies (5), coupons, archive records (12) |
| `UltimaTraining` | defence kills (10,000/2,000), defence pass, card purchase (1,000 MP), 17 training skills |
| `ShadowBounties` | boss rows, coin payouts, per-world weekly caps |
| `EtherionRelics` | energy, 12 missions, 6 relics, 17 cores, enhancement (phase 2) |
| `ShadowSupplies` | kill gauge, box, daily activation budget (phase 3) |

Currencies are quest point records, not items: the shop packets price every non-meso row with
`pointquestid/pointprice`, which our `ShopModule` already spends from the record's `point`
property.

| Currency | Record | Earned | Spent |
|---|---|---|---|
| Basic Bounty Coin | 506230 `point` | Shadow Bounties | Bounty shop tab 52 |
| Intermediate Bounty Coin | 506231 `point` | Shadow Bounties | Bounty shop tab 53 |
| Advanced Bounty Coin | 506232 `point` | Shadow Bounties | Bounty shop tab 54 |
| Alliance Credit | 600534 `point` | defence mission completions | Credit shop tabs 40/41 |
| Weekly earnings caps | 506229 `wPoint`, `wPoint2`, `wPoint3` | 3,000 / 2,000 / 100 | — |

The patch notes' item ids `4310481`, `4310483/84/85` are not what the client spends; the
capture's shop rows are authoritative.


Data files (`resources/data`, loaded with `DataTable.cached`, same shape as
`challenger-pass-272.tsv`):

- `ultima-supplies-272.tsv` — `level, item, count` (60 rows, reward names from the patch notes)
- `ultima-training-272.tsv` — `kind, key, name, v1..v6` (17 skills)
- `ultima-archive-272.tsv` — `records, item, count` (6 rows)
- `ultima-bounties-272.tsv` — `boss, difficulty, basic, intermediate, advanced` (33 rows)
- `ultima-shop-limits-272.tsv` — `shopid, itemid, limit, reset` (weekly / event / account)

## 4. Shops

Shop id = NPC template id, so the three shops are `9063985` (Bounty Coin), `9063978` (Meso),
`9063980` (Alliance Credit) — the exact ids and item prices come from the capture. The rows go in
one migration `V318_Ultima_Shops.sql`, inserted like `V314_Challenger_World_Shop.sql`.

`buylimit` is display-only today (`ShopModule` never enforces it), so per-account and weekly
limits get one scoped hook driven by `ultima-shop-limits-272.tsv`, keyed on the three shop ids
only. No schema change.

## 5. Item Burning Plus weekly pass

Already implemented (`buyPass`, `passesLeft`, `passRefusal`, button 3002). Gaps against the
screenshots: the dialog asks for a quantity ("Available Passes: 5") and the outcome for an empty
Maple Points balance is "Please make sure you have enough Maple Points and try again." Buy 1..N
passes in one go, cap at the passes left, keep the 1,000 MP each price.

## 6. Order of work (each unit verified before the next)

0. Settle the open opcode and map the button ids (instrumented build, one in-game pass).
1. Entry scripts + window open + record projection: `q102982s`, `1794_openUI`,
   `ultima_skill_checkUI`, `open_Eterion`, `2606BossEvent_OpenUI`, `open_materialSupport1`,
   `pt_in_993299900`.
2. Supply Report: ladder claim, coupons, 5/week, archive counting.
3. Training Report: defence counter, passes, card purchase, training levels.
4. Shops: migration + NPC scripts + limit hook.
5. Bounty coins from boss clears (feeds the Bounty shop).
6. IBP pass quantity.
7. Phase 2: Etherion Relics, Shadow Supplies, Chapter 1 quest scripts.

## 7. Decisions recorded

- Account truth in `coin_rewards`, records as projection (precedent `ChallengerMissions`).
  Alternative rejected: records as truth (`ChallengerPass`), because the docs say account-wide
  and a per-character record cannot carry that.
- Currencies as items, priced with `tokenitemid`, rather than point records: matches the shop
  packets, which carry token ids 4310481/4310483/4310484/4310485.
- One scoped shop-limit hook instead of teaching `ShopModule` a generic `buylimit` rule, to avoid
  changing shops that rely on `buylimit` being display-only.
