# 65980 [Mo Xuan] Guided by Candlelight - start (Feng, 9401347, Xuanshan Crossroad). The hand-in needs record chk=1
# ("Go to Candlewick Mountainside"), but Candlewick Mountainside (875000107) has no enter script to set it, and the
# client only offers a hand-in whose record is already there. Accepting sets it; the hand-in is with Feng (9401348) at
# Candlewick Mountainside, so the climb is still needed. q65980e sets it too, for anyone who took the quest earlier.
FENG = 9401347
GUIDED_BY_CANDLELIGHT = 65980

if sm.questStartDialogue(parentID, FENG):
    sm.setQuestEx(GUIDED_BY_CANDLELIGHT, "chk", "1")
sm.dispose()
