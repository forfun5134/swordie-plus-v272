# 65950 Gone but Not for Good: Feng at the docks
execfile("scripts/quest/_moxuan_story.py")
FENG = 9401278
MO_XUAN = 9401275
TO_XUANSHAN = 66980
line(FENG, "#face0#Ready to shove off?", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face0#I can't help but worry about leaving, but I've got to believe in them. So... yes.", param=BOX_CLOSEABLE)
line(FENG, "#face1#Daw, so thoughtful. You and Xiao Xiao both, now that I think about it. She was all worried about you this morning.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#Haha. She'll do a good job running things here--better than I could, that's for sure.", param=BOX_CLOSEABLE)
line(FENG, "#face1#Then we can take to the sea without regrets.", param=BOX_CLOSEABLE)
line(FENG, "#face0#Oh, right. Xiao Xiao wanted me to pass this along to you. Didn't think you'd accept it, comin' from her.", param=BOX_CLOSEABLE)
line(FENG, "#face1#It's a scroll passed down from master to master of the Xuanshan School. It'll teach you a way of poppin' back to Xuanshan anytime you want.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face4#Xiao Xiao... ", param=BOX_CLOSEABLE)
sm.completeQuest(TO_XUANSHAN)
sm.completeQuest(parentID)
sm.giveExp(13192)
sm.dispose()
