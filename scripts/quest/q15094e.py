# 15094 [Root Abyss] Chaos Vellum Crusher - end
CHAOS_VELLUM_CRUSHER_ITEM = 1142905
ALICIA = 1064002
CHAOS_VELLUM_CRUSHER = 15100

sm.setSpeakerType(4)
sm.setSpeakerID(ALICIA)
sm.sendNext("Your power is truly incredible, #b#h0##k! I can't believe you already defeated #bChaos Vellum#k.")
sm.sendSay("#b#h0##k, I'm sorry I doubted your ability.\r\nHere is #i1142905:# #b#t1142905##k as your gift.")
sm.completeQuest(parentID)
sm.giveItem(CHAOS_VELLUM_CRUSHER_ITEM)
sm.startQuest(CHAOS_VELLUM_CRUSHER)
sm.completeQuestNoCheck(CHAOS_VELLUM_CRUSHER)
sm.dispose()
