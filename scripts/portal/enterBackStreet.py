# Portal script enterBackStreet.
# Mu Lung Dojo entrance, back door: leads to the dojo's back street where Mu Gong waits, for The Shadow Knight's
# Letter (21744, once How to Meet Mu Gong 21745 is done) and Catch the Shadow Knight! (21747) (Aran), and Ren's
# With Open Eyes (36844).
REN_WITH_OPEN_EYES = 36844

if sm.hasQuest(21747) or (sm.hasQuest(21744) and sm.hasQuestCompleted(21745)) or sm.hasQuest(REN_WITH_OPEN_EYES):
    sm.warp(925040000, 1)
else:
    chr.chatMessage("You don't have permission to go back there.")
sm.dispose()
