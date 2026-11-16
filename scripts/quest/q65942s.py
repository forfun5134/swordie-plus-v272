# 65942 Eager Minds: Liu Yan and Liu Hu's eagerness, the Drill Hall scene follows
execfile("scripts/quest/_moxuan_story.py")
LIU_YAN = 9401287
LIU_HU = 9401288
MO_XUAN = 9401275
DRILL_HALL = 875003028
sm.playExclSoundWithDownBGM("VoiceWz2.img/Mukhyun/Nxa_D/Male/10", 100)
line(LIU_YAN, "#face0#Hello, Master!", True, param=BOX_CLOSEABLE)
sm.playExclSoundWithDownBGM("VoiceWz2.img/Mukhyun/Nxa_D/Male/11", 100)
line(LIU_HU, "#face0#Welcome! Heheh.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face0#Hmm...", param=BOX_CLOSEABLE)
sm.warp(DRILL_HALL)
sm.dispose()
