# 65938 In the Water: Zai Ying
execfile("scripts/quest/_moxuan_story.py")
FENG = 9401278
ZAI_YING = 9401296
line(FENG, "#face1#'Scuse me, kind sir. Seen any suspicious folks recently? Out wearing black by the warehouse, maybe?", True, param=BOX_CLOSEABLE)
line(ZAI_YING, "#face0#Bah, as if I'd allow such obvious miscreants to hang around there!", param=BOX_CLOSEABLE)
sm.setQuestEx(parentID, "NpcSpeech", "94012961")
sm.dispose()
