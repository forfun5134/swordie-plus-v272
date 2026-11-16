# 65941 A Steep Welcome: Xiao Xiao's talk before the school scenes
execfile("scripts/quest/_moxuan_story.py")
XIAO_XIAO = 9401277
MO_XUAN = 9401275
XUANSHAN_SCHOOL = 875003025
line(XIAO_XIAO, "#face2#Wow, you're back early, Brother!", True, param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face1#Luckily, I've got everything else we needed while you were out!", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face0#Huh? How did you...? Oh, did you talk to your father at the Merchant Guild?", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face8#Yeah. I knew he'd hear about what happened eventually and figured it would be better for me to just tell him and let him know I'm safe.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face1#Plus, he had some spare materials to share with us. Heehee.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face0#We owe him a debt, then.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face1#Oh, don't mind him. To him we're just another investment.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face1#And you know my dad only invests in things he knows will be big someday, so I just know we'll succeed!", param=BOX_CLOSEABLE)
sm.warp(XUANSHAN_SCHOOL)
sm.dispose()
