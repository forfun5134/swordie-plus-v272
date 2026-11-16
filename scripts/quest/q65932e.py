# 65932 Homeward Bound: the talk that ends it
execfile("scripts/quest/_moxuan_story.py")
DOCTORS_RESIDENCE = 875003013
line(MO_XUAN, "#face1#For all that complaining, you're pretty quick on your feet.", True, param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face1#Heehee. Running is nothing.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face8#But look what I found.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face8#This poor Lindaer seems sick.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face0#Let's see...", param=BOX_CLOSEABLE)
sm.playSound("Sound/SoundEffWz2.img/Mukhyun/rindal1", 100)
line(MO_XUAN, "#face0#Hmm. We need to get it to a doctor as soon as possible.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face3#Back to Hejin, then!", param=BOX_CLOSEABLE)
sm.warp(DOCTORS_RESIDENCE)
sm.dispose()
