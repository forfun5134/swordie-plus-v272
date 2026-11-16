# 65938 In the Water: Shi Zheng names the poison
execfile("scripts/quest/_moxuan_story.py")
SHI_ZHENG = 9401297
XIAO_XIAO = 9401277
FENG = 9401278
MO_XUAN = 9401275
line(SHI_ZHENG, "#face0#Ah, back again, hopefully without more animals in tow...", True, param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face4#Hello! We were just wondering, do you know what that poison from the other day was called?", param=BOX_CLOSEABLE)
line(SHI_ZHENG, "#face0#It was San Gong Poison.", param=BOX_CLOSEABLE)
line(FENG, "#face3#That's some nasty stuff...", param=BOX_CLOSEABLE)
line(SHI_ZHENG, "#face0#Oh? You know of it.", param=BOX_CLOSEABLE)
line(FENG, "#face3#'Course, masters and elders at all the big schools have outlawed it. The victim won't even know they're poisoned until they tap into their qi, and by then they have a slim chance of living.", param=BOX_CLOSEABLE)
line(SHI_ZHENG, "#face0#Indeed. And Lindaers are one with their qi, so as soon as it drank the water, the poison took hold.", param=BOX_CLOSEABLE)
line(SHI_ZHENG, "#face0#If you two hadn't come when you did, it surely would have perished.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face5#...", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face6#Um. Doctor, about the poison...", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face6#When the poison activates... does it hurt?", param=BOX_CLOSEABLE)
line(SHI_ZHENG, "#face0#To have one's flow of qi disrupted is said to feel similar to the twisting of one's organs...", param=BOX_CLOSEABLE)
sm.completeQuest(parentID)
sm.giveExp(5146)
sm.dispose()
