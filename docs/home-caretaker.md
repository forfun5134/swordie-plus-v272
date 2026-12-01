# Home caretaker (Amy / Alvin) - notes

GMS 272.3. Sources: packet captures and screenshots (Sena, 2026-11-21/22), a GMS Home guide video.

## Records
- 500773 (caretaker): `manager` 1 Alvin / 0 Amy, `managerHide`, `lTime` (next caretaker change allowed,
  yy/MM/dd/HH/mm, 10 minutes after a change), `talkDate`, `buffDate`, `resetDate`.
- 501465 Amy / 501466 Alvin (attributes, 0-100), keys in the guide's order:
  `s1` Housework, `s2` Decorating, `s3` Shopping, `s4` Hospitality, `s5` Closeness. Also seen: `askR`, `bonusTalk`.

## Attributes (GMS guide)
| Attribute | Effect | Server |
|---|---|---|
| Housework | longer daily Caretaker Buff | not used: the buff is the captured 15 min |
| Decorating | more chance of an extra reward when shopping for furnishings | not implemented |
| Shopping | less time to shop for furnishings | done (`homeShopping.py`: the captured "additional reduction bonus") |
| Hospitality | more visitors in your Home at once | not implemented |
| Closeness | stronger daily Caretaker Buff, one level per 20 | done (`Home.applyCaretakerSupport`) |

Closeness can drop if you ignore your caretaker for a long time (amount and timing not known; not implemented).

## Caretaker Buff (GMS guide; matches `Home.CARETAKER_VALUES`)
| | Lv1 | Lv2 | Lv3 | Lv4 | Lv5 | Lv6 |
|---|---|---|---|---|---|---|
| EXP | 5% | 6% | 7% | 8% | 9% | 10% |
| Boss damage | 10% | 11% | 12% | 13% | 14% | 15% |
| ATT / M.ATT | 15 | 18 | 21 | 24 | 27 | 30 |
| Critical Rate | 10% | 12% | 14% | 16% | 18% | 20% |

## Daily talk (`scripts/npc/homeCaretakerMenu.py`)
Each branch raises one attribute plus Closeness, by its own amounts (Amy's weather talk raised Decorating, so the
attribute isn't tied to the caretaker). Dialogue packets: the caretaker's lines with choices are AskMenu from the
Caretaker spot 9400930 (speaker type 4, flags 0x84, caretaker as inner speaker), the topic menu flags 0x82, the
caretaker's last line box chat (type 3, flags 0x24) and the reward box chat as the player (type 3, flags 0x38).
Record 500773 also gets `affDown` (a date; likely when Closeness last dropped or was checked).

| Caretaker | Topic -> reply | Gain | Source |
|---|---|---|---|
| Alvin | What are you up to today? -> What are you going to make her? | Decorating +3, Closeness +1 | capture |
| Alvin | How's the weather today? -> Any plans today, Alvin? | Decorating +5, Closeness +2 | guide video |
| Amy | What are you up to today? -> I'd love to go with you, but I'm pretty busy... | Shopping +2, Closeness +5 (`bonusTalk=1`) | capture |
| Amy | How's the weather today? -> The weather doesn't seem too bad... (reply confirmed by Sena) | Decorating +2, Closeness +3 (`bonusTalk=0`) | capture |
| Amy | How's the weather today? -> I don't think I've ever heard of that kind of weather. | Hospitality +3, Closeness +1 | capture Amy-Weather-Dont-Think |
| Amy | What are you up to today? -> If Miranda isn't going, I doubt Ethan will be interested. | Housework +1, Closeness +2 | capture 2026-11-22 22:11 |
| Amy | I have a question! | none, and the day's talk stays available | capture 2026-11-22 22:11 |
| Amy | What are you up to today? -> Isn't the forest dangerous? | Hospitality +2, Closeness +3 | capture Amy-Forest-Option-Shopping |
| Amy | What are you up to today? (buff practice, 2026-11-23) -> That's not true! You've gotten much better at it!... (reply confirmed by Sena) | Decorating +4, Closeness +5 | capture NisosIce-Amy-01 |
| Alvin | I have a question! -> Don't you want to leave Querencia...? -> You really do like Querencia, don't you? (reply confirmed by Sena) | Shopping +2, Closeness +6 | capture NisusWH-Alvin-01 |
| Alvin | What are you up to today? (furniture store, 2026-11-24) -> Why do you want to see other people's designs? (reply confirmed by Sena) | Shopping +1, Closeness +5 | capture Alvin-Doing-Today-Market |
| Alvin | What are you up to today? (furniture store) -> Let me know if you find any cool new furnishings. | Hospitality +1, Closeness +2 | capture alvin-up_to-market-cool |
| Alvin | What are you up to today? (buff practice) -> ...Why would you do that in the town square? | Housework +1, Closeness +1 | capture alvin-up_to-buff_practice-why |
| Amy | How's the weather today? (burgers) -> You mean because it's warm and sunny out? | Housework +1, Closeness +3 | capture amy-weather-burgers-sunny |
| Amy | How's the weather today? (orange juice) -> I'm guessing it's pretty hot out there... | Housework +5, Closeness +3 | capture amy-weather-orange_juice-hot |
| Amy | How's the weather today? (orange juice) -> I don't think I've ever heard of that kind of weather. | Housework +3, Closeness +3 | capture amy-weather-orange_juice-dont_think |
| Amy | What are you up to today? (sunbathing) -> ...Uhh, I think you mean vitamin D... | Housework +5, Closeness +3 | capture questamy-what_doing_today-vitamin_d |
| Alvin | What are you up to today? (market) -> Does it have to be violets? | Decorating +5, Closeness +4 | capture alvin-doing_today-violets |
| Amy | How's the weather today? (hot cocoa) -> Oh. That's good to know, thanks. | Housework +3, Closeness +2 | capture amy-cocoa-good_to_know |
| Amy | How's the weather today? (orange juice) -> Do you want some orange juice? | Shopping +3, Closeness +2 | capture amy-orange_juice-do_you_want |
| Amy | What are you up to today? (buff practice) -> I agree. You should keep practicing. | Housework +1, Closeness -2 | capture amy-buff_practice-keep_practicing |
| Alvin | What are you up to today? (buff practice) -> That's good to hear! | Shopping +5, Closeness +3 | capture alvin-buff_practice-good_to_hear |
| Alvin | What are you up to today? (buff practice) -> I appreciate you doing all that for me. | Decorating +5, Closeness +2 | capture alvin-buff_practice-appreciate |
| Amy | What are you up to today? (buff practice) -> It's okay if you're not that good at it. Just keep trying! | Decorating +1, Closeness +3 | capture amy-buff_practice-its_okay |
| Amy | What are you up to today? (sunbathing) -> That sounds like fun! | Decorating +3, Closeness +2 | capture amy-sunbathing-sounds_like_fun |
| Amy | What are you up to today? (sunbathing) -> I like to get a little cleaning done on nice days like this. | Housework +5, Closeness +1 | capture amy-sunbathing-cleaning |
| Alvin | What are you up to today? (buff practice) -> That's good to hear! (again, 2026-11-30) | Decorating +4, Closeness +4 | capture alvin-buff_practice-good_to_hear2 |
| Amy | How's the weather today? (cocoa) -> Maybe you're just tired? (again, 2026-11-30) | Housework +4, Closeness +1 | capture amy-weather-cocoa-youre_tired |
| Alvin | What are you up to today? (furniture store) -> Please say hello to Miranda for me. | Decorating +2, Closeness +4 | capture alvin-market-say_hello_to_miranda |
| Amy | What are you up to today? (buff practice) -> I agree. You should keep practicing. (again, 2026-12-01) | Shopping +5, Closeness -3 | capture amy-buff_practice-keep_practicing2 |
| Amy | What are you up to today? (picnic) -> If Miranda isn't going, I doubt Ethan will be interested. (again, 2026-12-01) | Shopping +2, Closeness +1 | capture amy-what_doing-picnic-ethan_interested |
| Amy | What are you up to today? (picnic) -> I'd love to go with you... (again, 2026-11-28) | Shopping +5, Closeness +3 | capture amy-what_doing-forest-love_to_go |

A branch not recorded yet still gives the day's reward, without an answer line (its words aren't known). The
reward varies: the picnic's first reply gave Shopping +2, Closeness +5 one day and +5, +3 another, and the same reply
raised a different attribute on different days (Alvin's "That's good to hear!": Shopping, then Decorating; Amy's
"Maybe you're just tired?": Decorating, then Housework). Every captured talk raised an attribute 1-5 and Closeness
1-6, and one lowered Closeness by 2, then 3 the next time. Here (inferred) every reply raises a random attribute by 1-5 and Closeness by
1-6; that reply lowers Closeness by 2-5. An "I have a question!" answer raises Closeness by 4-8. The community
sheet "Maplestory Housing - Talk Options" (GMS players' entries, 2024-10-02) backs the ranges: talks +1-5 for one of the
four attributes and +1-6 Closeness, questions +4-8, gifts +10-15 (gifts aren't built), and -5 for that reply once. The table's attributes and amounts are what each capture gave. A topic's talk changes: GMS gave two
characters different weather talks on the same day (2026-11-25), so it isn't one talk per day for everyone. How GMS
picks isn't known; here each topic's talk is random per character and day. Also not known: what `bonusTalk` does,
and how GMS picks the click greetings (random here).

## [Home] A Neighborly Competition (500766)
Opens once record 64612 has `furniture` 15 or more (Quest.wz). GMS 272.3 (capture questamy-what_doing_today-vitamin_d,
2026-11-26): starting it plays Amy's three lines about visiting neighbors, completes the quest at once with the
quest-complete effect, and turns on the Home bar's random visit button (500767 key 5). Visiting a random house
(Housing_RequestRandomVisit) isn't implemented yet.
