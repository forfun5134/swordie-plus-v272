# 65949 New Beginnings: Yun Jing
execfile("scripts/quest/_moxuan_story.py")
YUN_JING = 9401285
MO_XUAN = 9401275
line(YUN_JING, "#face0#You can count on us to ensure the Xuanshan School's safe recovery. So go and put your full focus on what's ahead.", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#Thank you. That's more of a relief than you know.", param=BOX_CLOSEABLE)
line(YUN_JING, "#face0#In times like these, we have no choice to do our bests.", param=BOX_CLOSEABLE)
sm.setQuestEx(parentID, "NpcSpeech", "94013251/94013322")
sm.dispose()
