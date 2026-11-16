# 15092 [Root Abyss] Chaos Pierre Crusher
ALICIA = 1064002
CHAOS_PIERRE_CRUSHER = 15098
CHAOS_PIERRE_CRUSHER_MEDAL = 1142903
QUEST_ALERT = 1099

sm.setSpeakerType(4)
sm.setSpeakerID(ALICIA)
sm.sendNext("Your power is truly incredible, #b#h0##k! I can't believe you already defeated #bChaos Pierre#k.")
sm.sendSay("#b#h0##k, I'm sorry I doubted your power.\r\nHere is #i1142903:# #b#t1142903##k as promised.")
sm.giveItem(CHAOS_PIERRE_CRUSHER_MEDAL)
sm.completeQuest(parentID)
sm.startQuestNoCheck(CHAOS_PIERRE_CRUSHER)
sm.setQuestEx(QUEST_ALERT, "qid", str(CHAOS_PIERRE_CRUSHER))
sm.completeQuestNoCheck(CHAOS_PIERRE_CRUSHER)
sm.dispose()
