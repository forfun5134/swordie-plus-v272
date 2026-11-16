# 65938 In the Water: Xiang Xiang
execfile("scripts/quest/_moxuan_story.py")
XIANG_XIANG = 9401294
FENG = 9401278
MO_XUAN = 9401275
XIAO_XIAO = 9401277
line(XIANG_XIANG, "#face0#Have I seen anyone suspicious? No, but Ju Ji did.", True, param=BOX_CLOSEABLE)
line(FENG, "#face0#How about Yun Wu? Has he come down from the mountain lately?", param=BOX_CLOSEABLE)
line(XIANG_XIANG, "#face0#Not that I've heard. Don't tell he's got something to do with those outsiders.", param=BOX_CLOSEABLE)
line(FENG, "#face0#Now when did I say anything like that?", param=BOX_CLOSEABLE)
line(XIANG_XIANG, "#face0#Mhm. I'll let it slide for now.", param=BOX_CLOSEABLE)
line(XIANG_XIANG, "#face0#Oh, right, while I have you, Mo Xuan. People have been hearing strange noises at the abandoned building at the edge of town. Everyone's too chicken to give it a look.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face4#Oh, uh... Good to know.", param=BOX_CLOSEABLE)
line(XIANG_XIANG, "#face0#So... could you check it out for us?", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face6#I've got some unfinished business to attend to first.", param=BOX_CLOSEABLE)
line(XIANG_XIANG, "#face0#O-of course! I'm sure you're already so busy, hahaha...", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face8#(...Brother...) ", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face3#(If we hadn't spent so much time helping out yesterday, could we have prevented the attack...?) ", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face0#We'll be back as soon as we finish up what we're doing.", param=BOX_CLOSEABLE)
line(FENG, "#face0#Next stop, Ju ji.", param=BOX_CLOSEABLE)
sm.setQuestEx(parentID, "NpcSpeech", "94012961/94013182/94012943")
sm.dispose()
