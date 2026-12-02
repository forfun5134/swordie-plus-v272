# Portal script enterBackStreet.
# Mu Lung Dojo entrance, back door: leads to the dojo's back street where Mu Gong waits, for The Shadow Knight's
# Letter (21744, once How to Meet Mu Gong 21745 is done) and Catch the Shadow Knight! (21747) (Aran).
# The v271 quests (the 217xx ones are blocked in the v271 Quest.wz): The Shadow Knight's Letter (36938), Mu Gong's Test
# (36939) and Catch the Shadow Knight! (36940) all meet Mu Gong (2091007) back here.
# Ren's 4th job, With Open Eyes (36844), sends you here too: its QuestInfo says to go up via the flag right of the
# dojo entrance, and Mu Gong's talk (q36844_talk) is at the top of the back alley.
if sm.hasQuest(21747) or (sm.hasQuest(21744) and sm.hasQuestCompleted(21745)) \
        or sm.hasQuest(36938) or sm.hasQuestCompleted(36938) and not sm.hasQuestCompleted(36940) \
        or sm.hasQuest(36844):
    sm.warp(925040000, 1)
else:
    chr.chatMessage("You don't have permission to go back there.")
sm.dispose()
