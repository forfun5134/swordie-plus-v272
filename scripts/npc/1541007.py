# Rondo (Six Path Crossway 104020000). Rondo's Hat (36326): the hat is in the bush on the scene map (npc/bush_talk.py).
OLD_WISCONSIN = 4036848
QUEST = 36326

sm.setSpeakerID(1541007)
if sm.hasQuest(QUEST) and not sm.hasItem(OLD_WISCONSIN):
    sm.sendSayOkay("My hat...")
elif sm.hasQuest(QUEST):
    sm.sendSayOkay("Is that my hat? Give it here, quick!")
elif sm.hasQuestCompleted(QUEST) and not sm.hasQuestCompleted(36327):
    sm.sendSayOkay("You want to know about my hat? ...Fine. Ask me properly.")
else:
    sm.sendSayOkay("Hm? What do you want? Don't look at my hat.")
sm.dispose()
