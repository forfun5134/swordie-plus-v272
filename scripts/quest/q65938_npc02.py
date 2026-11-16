# 65938 In the Water: the Hejin local
execfile("scripts/quest/_moxuan_story.py")
HEJIN_LOCAL = 9401298
FENG = 9401278
MO_XUAN = 9401275
line(HEJIN_LOCAL, "#face0#Hmm... When you say 'suspicious' all I can think of are the southern bandits, but that's no concern now thanks to the Xuanshan School!", True, param=BOX_CLOSEABLE)
line(HEJIN_LOCAL, "#face0#At least... I hope so, right? You did get them all, didn't you?", param=BOX_CLOSEABLE)
line(HEJIN_LOCAL, "#face0#Oh, listen to me being a worrywart. Sorry, I should know better than to question you all. Haha.", param=BOX_CLOSEABLE)
line(FENG, "#face0#Err... So, is that 'no,' then?", param=BOX_CLOSEABLE)
line(HEJIN_LOCAL, "#face0#No! I mean... Yes, it's a 'no.' I'm sure the tavern keep across the way could help you out, though. She knows everything that goes on around here!", param=BOX_CLOSEABLE)
line(FENG, "#face0#Thanks for the tip, miss.", param=BOX_CLOSEABLE)
line(FENG, "#face3#Case you were wonderin', I've kept word of what went down at the school from gettin' out.", param=BOX_CLOSEABLE)
line(FENG, "#face3#Better that way for the time being.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face5#Thank you, Feng.", param=BOX_CLOSEABLE)
line(FENG, "#face0#Don't mention it, kid.", param=BOX_CLOSEABLE)
sm.setQuestEx(parentID, "NpcSpeech", "94012961/94013182")
sm.dispose()
