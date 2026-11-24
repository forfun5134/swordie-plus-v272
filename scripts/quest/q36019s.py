# [Ramuramu] Dawn Guardian Angel Ring (36019), start - Chief Slime (1013502, Lv 210, after 36013).
# Quest.wz has no dialogue for it (Say is empty); the quest's own summary is "The Guardian Angel Ring can be converted
# into the more powerful Dawn Boss Accessory." The scroll is handed over when the quest is handed in (q36019e).
if sm.hasQuestCompleted(36013) and not sm.hasQuestCompleted(parentID):
    if sm.hasQuest(parentID) or sm.sendAskAccept("The Guardian Angel Ring can be converted into the more powerful Dawn Boss Accessory. Shall I give you the scroll for it?"):
        if not sm.hasQuest(parentID):
            sm.startQuest(parentID)
sm.dispose()
