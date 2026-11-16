# Forest (1541067), Maple Tree Hill: the piles of leaves where Sugar's hairpin is (36301)
HAIRPIN = 4036846
QUEST = 36301

if sm.hasQuest(QUEST) and not sm.hasItem(HAIRPIN):
    if sm.canHold(HAIRPIN):
        sm.setQuestEx(QUEST, "maple", "1")
        sm.giveItem(HAIRPIN)
        sm.reservedEffectRepeat("Map/Obj/guide.img/tutorial/key/8", False, False, 0, 0, 1)
    else:
        sm.chatScript("Make room in your Etc inventory first.")
sm.dispose()
