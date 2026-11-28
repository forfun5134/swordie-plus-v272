# 65928 Mission Briefing: the talk that ends it
execfile("scripts/quest/_moxuan_story.py")
SHOP_TALK = "94012951"

if SHOP_TALK not in (sm.getQuestEx(parentID, "NpcSpeech") or "").split("/"):
    line(XIAO_XIAO, "Let's go to the nearest shop and hear more about what's going on! ", True, param=BOX_CLOSEABLE)
else:
    line(XIAO_XIAO, "#face0#Look at all those little guys. There's so many!", True, param=BOX_CLOSEABLE)
    line(MO_XUAN, "#face1#No kidding.", param=BOX_CLOSEABLE)
    sm.completeQuest(parentID)
    sm.giveExp(964)
sm.dispose()
