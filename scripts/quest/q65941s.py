# 65941 A Steep Welcome: Xiao Xiao asks for timber
execfile("scripts/quest/_moxuan_story.py")
XIAO_XIAO = 9401277
MO_XUAN = 9401275
line(XIAO_XIAO, "#face1#Hey, Brother! Get this, as soon as I put the flyers, people seemed super interested.", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face0#Oh, that's good.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face8#One problem, though...", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face0#What is it?", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face8#Even if new students come, we don't have anywhere for them to train.", param=BOX_CLOSEABLE)
sm.lockInGameUI(True, False)
sm.sendDelay(2000)
sm.sendDelay(2000)
sm.lockInGameUI(False, True)
line(MO_XUAN, "#face0#Ah, I didn't think this through...", True, param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face1#To be honest, I didn't either... It just occurred to me when I got back here and had a chance to breathe.", param=BOX_CLOSEABLE)
if ask(XIAO_XIAO, "#face1#Sorry to give you more work right away, but could you collect some wood for fixing stuff up?"):
    line(XIAO_XIAO, "#face1#For now we need 10 #i4036721:# #t4036721:# items! Oh, but what if even more show up than I think? That'd be a good problem to have.", True, param=BOX_CLOSEABLE)
    sm.startQuest(parentID)
sm.dispose()
