# 65949 New Beginnings: Yun Hao
execfile("scripts/quest/_moxuan_story.py")
YUN_HAO = 9401286
MO_XUAN = 9401275
line(YUN_HAO, "#face0#Tell me, are you really going to be okay? I fear we're tasking you with far too much, far too quickly.", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#I'll be all right. I need to do this.", param=BOX_CLOSEABLE)
line(YUN_HAO, "#face0#I see. Just so you know, after some reflection, I believe I may be best suited for taking over the school's administrative work. Someone has to keep our coffers from coming up empty, after all.", param=BOX_CLOSEABLE)
sm.setQuestEx(parentID, "NpcSpeech", "94013251/94013322/94013333")
sm.dispose()
