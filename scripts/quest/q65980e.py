# 65980 [Mo Xuan] Guided by Candlelight (Feng, Candlewick Mountainside): the quest asks you to reach Candlewick
# Mountainside (record chk=1), and nothing set it. Talking to Feng there does, then hands the quest in.
FENG = 9401348
CANDLEWICK_MOUNTAINSIDE = 875000107
if sm.getFieldID() == CANDLEWICK_MOUNTAINSIDE and sm.getQuestEx(parentID, "chk") != "1":
    sm.setQuestEx(parentID, "chk", "1")
sm.questEndDialogue(parentID, FENG)
sm.dispose()
