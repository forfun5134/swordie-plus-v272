# 65928 Mission Briefing: asking the shopkeepers about the animals
execfile("scripts/quest/_moxuan_story.py")
TUTORIAL_TARGET_QUEST = 1951
HEJIN_TOWN = 875001000
line(XIAO_XIAO, "#face4#So, where should we stop by first?", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#Xiao Xiao... What was the mission assigned to you?", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face4#Err... Um... Animals around the village have become violent. They've been damaging businesses and attacking travelers in the countryside. I'm supposed to take care of them.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#Why don't you start by asking around to learn more about the animals' whereabouts?", param=BOX_CLOSEABLE)
if ask(XIAO_XIAO, "#face3#Oh! Good idea, Brother! Let's visit the #eshop in the middle of town#n."):
    sm.startQuest(parentID)
    sm.setQuestEx(TUTORIAL_TARGET_QUEST, "targetMapID", str(HEJIN_TOWN))
    sm.setQuestEx(TUTORIAL_TARGET_QUEST, "questID", "0")
sm.dispose()
