# 65938 In the Water: Ju Ji
execfile("scripts/quest/_moxuan_story.py")
JU_JI = 9401295
MO_XUAN = 9401275
FENG = 9401278
XIAO_XIAO = 9401277
line(JU_JI, "#face0#I sure did see something strange. It was three or four days ago now near the road going up to the Xuanshan School.", True, param=BOX_CLOSEABLE)
line(JU_JI, "#face0#I was knelt down, picking flowers when something went whoosh straight over my head.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face0#What was it?", param=BOX_CLOSEABLE)
line(JU_JI, "#face0#No idea. No idea where it was headed either.", param=BOX_CLOSEABLE)
line(FENG, "#face1#Well, we appreciate you cooperation, miss.", param=BOX_CLOSEABLE)
line(FENG, "#face0#Hmm. Learned a few odds and ends, but nothin' worth callin' a lead.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face4#Wait... the Lindaer!", param=BOX_CLOSEABLE)
line(FENG, "#face3#The what now?", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face4#Last night on our way back up the mountain, we found a collapsed mystical animal on the ground.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face0#We took it to the doctor in town and he analyzed the water the Lindaer drank.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face3#He seemed to know stuff about the poison in it, so maybe he knows what it's called! Would that be a lead?", param=BOX_CLOSEABLE)
line(FENG, "#face3#A meaty one! Time to pay the doc a visit.", param=BOX_CLOSEABLE)
sm.setQuestEx(parentID, "NpcSpeech", "94012961/94013182/94012943/94012954")
sm.dispose()
