# 65949 New Beginnings: Liu Yan and Liu Hu
execfile("scripts/quest/_moxuan_story.py")
LIU_YAN = 9401287
LIU_HU = 9401288
MO_XUAN = 9401275
line(LIU_YAN, "#face0#Hey. Master Xiao Xiao told us about how you have to go and all.", True, param=BOX_CLOSEABLE)
line(LIU_HU, "#face0#I was really looking forward to learning from you...", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#I won't be gone forever, you know. I'm leaving so I can restore this school to what it once was so students like you can have the experience you deserve.", param=BOX_CLOSEABLE)
line(LIU_HU, "#face0#Right, I guess you've got a point.", param=BOX_CLOSEABLE)
line(LIU_HU, "#face0#Say, we were going to hold off on telling you, but since you're leaving... when you defeated the southern bandits, you saved our lives.", param=BOX_CLOSEABLE)
line(LIU_HU, "#face0#Our parents and many others, too.", param=BOX_CLOSEABLE)
line(LIU_YAN, "#face0#So we made the trek here so we could join the school and learn to help others the way you helped us.", param=BOX_CLOSEABLE)
line(LIU_YAN, "#face0#By the time you get back, you won't even recognize us, Master!", param=BOX_CLOSEABLE)
sm.setQuestEx(parentID, "NpcSpeech", "94013251")
sm.dispose()
