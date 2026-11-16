# 15093 [Root Abyss] Chaos Crimson Queen Crusher - end
CHAOS_CRIMSON_QUEEN_CRUSHER_ITEM = 1142904
ALICIA = 1064002
CHAOS_CRIMSON_QUEEN_CRUSHER = 15099

sm.setSpeakerType(4)
sm.setSpeakerID(ALICIA)
sm.sendNext("Your power is truly incredible, #b#h0##k! I can't believe you already defeated #bChaos Crimson Queen#k.")
sm.sendSay("#b#h0##k, I'm sorry I doubted your power.\r\nHere is #i1142904:# #b#t1142904##k as promised.")
sm.completeQuest(parentID)
sm.giveItem(CHAOS_CRIMSON_QUEEN_CRUSHER_ITEM)
sm.startQuest(CHAOS_CRIMSON_QUEEN_CRUSHER)
sm.completeQuestNoCheck(CHAOS_CRIMSON_QUEEN_CRUSHER)
sm.dispose()
