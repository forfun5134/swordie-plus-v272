# Home episodes - notes

From a GMS Home guide video (Sena, 2026-11-22). The episode quests that follow the tutorial. Not captured; built with
placeholder lines (see "Implementation" below).

| Episode | Requirement | Quest items | Rewards |
|---|---|---|---|
| Basic | Complete the tutorial | - | Furniture |
| Ep 1 | Collect 20 furniture | Salad x10 (24 Hr Mobile Store, Cursed Temple - Another Door); Meat x10 (town general store); Super Expensive Makeup Kit x10 (monsters at Kerning Tower 5F Cosmetic Shops <1> or <2>) | Blueprints |
| Ep 2 | Collect 15 blueprints | Severed Antenna x50 (monsters at Scrapyard Hill 4) | Colonial-Style Home, Period Shopping catalog |
| Ep 3 | Collect 25 blueprints | Fruit Juice x1 (talk to Little Richie, Gold Beach Resort); Sunrise Dew x10 (town general store); El Nath Mountain Ice x10 (monsters at Ice Valley 1 or 2); Post Flyer (use the Cafe Hiring Flyer item in Henesys and Kerning City); Apple x5, Lemon x5 (town general store) | Beach Townhouse, Townhouse Shopping catalog, Caretaker Jenny |

Unlocks:
- Ep 2: claim Mushroom House Collection Rewards 3 and 6.
- Ep 3: claim Mushroom House Collection Rewards 3, 6 and 9 and Period Collection Reward 3, **or** Mushroom House
  Collection Rewards 3 and 6 and Period Collection Rewards 3, 5 and 7.

## Implementation (`HomeEpisodes.java`, `scripts/quest/_homeEpisode.py`, `q<id>s/e.py`)

Quest.wz v272: each episode is an opening quest, then a chain that holds the story, hand-ins and objectives (Check
items, records, npcSpeech talks). The scripts carry placeholder lines (QuestInfo text): GMS's scenes aren't captured.

| Episode | Opening | Chain |
|---|---|---|
| 1 | 500764 Town Meeting: Caretaker spot at 20 furniture; Kenneth's House sets 64620 dir=1; ends at Kenneth | 64620 Ethan (Kenneth's House; the forest sets 64621 end=1), 64621 Salad x10, 64622 Meat x10 (Jeffrey, forest), 64623 Makeup Kit x10 (Ethan, forest), 64624 back to the square (64624 end=1), 64619 Jeffrey's Gift (Cozy Mushroom House Blueprints), 64625 housewarming (Caretaker spot) |
| 2 | 500765 The Postcard: Lv. 200, housing >= 15, EP1; Lith Harbor sets 64627 enter=1; ends at Amy 9400944 | 64627 Tru, 64628 Severed Antenna x50, 64629 Little Richie, 64630 the Slimes (871000021, chk), 64631 Commerci (enter), 64632 talks there, ends at Maestra Fiametta, 64633 home (chk; Caretaker spot) |
| 3 | 501024 Unquenched Thirst: auto-start, housing >= 25, EP2; ends at the Caretaker spot at once | 65433 juice (Little Richie talk), 65434 Sunrise Dew 2020014 x10 + El Nath Mountain Ice x10, 65435, 65436 talks, 65437 flyers (Henesys chk1, Kerning City chk2), 65438 interviews, 65439, 65440, 65441 Apple x5 + Lemon 2010004 x5, 65442, 65443, 65444 Jenny |

Inferred (not captured):
- Which step sets the next quest's start record: the step before it, in the Check order (500764 -> 64620 start, 64624
  -> 64619 / 64625 start and 500764 end, 500765 -> 64627 start, 501024's start -> 65433 start).
- Rewards (MapleStory Wiki, Home: the building customizations' sources; Quest.wz QuestInfo for the blueprints):
  Episode 1's Cozy Mushroom House parts on completing 64624 Jeffrey Goes to Town (64619 gives the Cozy Mushroom House
  Blueprints, which only unlock plans the tutorial already gave); Episode 2's Colonial-Style parts and the
  Colonial-Style Home Blueprint (2630597) on completing 64633 A Gift from Mom and Dad; Episode 3's Beach Townhouse parts
  and Beach Townhouse Blueprint (2631801) on 65445 The First and Last Paycheck (auto-start after 65443). EP1 / EP2 /
  EP3 in 64612 with 64625, 64633 and 65445. 501024 ends at the Caretaker spot at once (no end condition); 65444 makes Jenny a caretaker.
- Where the travelling Amy (9400944: Lith Harbor, Gold Beach, Commerci), Jenny (square fountain, cafe), Swanson and
  Hallowkitty (cafe) stand: they're in no map's life, so HomeEpisodes spawns them while a step needs them.
- 64630's Slimes: ten of Gold Beach's seaside Slimes in 871000021, then back to Gold Beach Resort.
- The flyer (2631793, given with 65437) counts on use or on arriving in Henesys / Kerning City with it (its Item.wz
  reqQuestOnProgress names 65436).
- The episodes' hidden NPCs (Ethan, Jeffrey, the square's Amy and Alvin) show by their Npc.wz conditions on those
  records; the client handles them.
- Drops (V358): the Makeup Kit, Severed Antenna and Mountain Ice drop for characters on 64623, 64628 and 65434 (the
  quests Quest.wz names them in).
- Not built: the episode scene maps (871000015-871000030 and the like).

## Event houses (not GMS)
Halloween Manor, Two-Story Maplemas Cabin and Eastern-Style Home came only from limited events on GMS. With the world
setting home_event_shop on (default; off in the GMS-like preset), Miranda's Shop sells their blueprints, expansion
blueprints, building packs and event furnishings for Home Coin (resources/data/home-event-shop.tsv, V359; prices
this server's choice). The Eastern-Style Home Expansion Blueprint (2634289) unlocks templates 27-28 directly; its
description says it starts an expansion quest, which isn't built.
V360 adds, under the same setting, the 241 other furnishings no source here gives (event, collaboration and seasonal
ones with an English name; the Dimensional Tower and Challenger awards and the KMS-only ones left out), 2 Home Coin
each.
