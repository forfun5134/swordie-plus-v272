# 65927 Onwards, to Hejin!: Xiao Xiao and Mo Xuan set out for the mission
execfile("scripts/quest/_moxuan_story.py")
XUANSHAN_SCHOOL_MAIN_HALL = 875003009
line(XIAO_XIAO, "#face0#Sheeeesh. Talk about uptight. Even Master doesn't talk so formal.", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#Well, beyond being the eldest disciple, Yun Wu is definitely the most fit to be the next master.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face5#Really? That guy? Shouldn't the person who understands the school's teachings best be the next master?", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#All the more reason for it to be him, then. He's the most skilled student we have.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face0#Well, sure, but don't you feel like he's skimping in the 'never turn a blind eye to those in need' part that Master always brings up?'", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face1#'Cause I know someone who sure doesn't.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face2#You!", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face2#Okay, okay. That's enough of that.", param=BOX_CLOSEABLE)
if ask(XIAO_XIAO, "#face2#Then are you ready to hit the road?"):
    line(XIAO_XIAO, "#face3#Watch out, Hejin! Here comes Xiao Xiao!", True, param=BOX_CLOSEABLE)
    sm.warp(XUANSHAN_SCHOOL_MAIN_HALL)
sm.dispose()
