# 65951 A Storybook World: Mo Xuan boards the ship
execfile("scripts/quest/_moxuan_story.py")
MO_XUAN = 9401275
FENG = 9401278
LITH_HARBOR = 875003036
line(MO_XUAN, "#face0#So, this is Victoria Island...", True, param=BOX_CLOSEABLE)
line(FENG, "#face1#Lith Harbor, to be exactly. Completely different kinda feel to Xuanshan, isn't it?", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face0#Both here and Hejin are port towns, but I feel like I've stepped into a storybook.", param=BOX_CLOSEABLE)
line(FENG, "#face0#Well, between all the shallows and quick currents in the bay of Jianghu, it's not too surprising that we've been cut off from the rest of the world for the most part.", param=BOX_CLOSEABLE)
line(FENG, "#face0#Thankfully, our guide should be here any minute now.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face0#When did you set that up?", param=BOX_CLOSEABLE)
line(FENG, "#face2#Y'know I'm more capable than I look, don'tcha?", param=BOX_CLOSEABLE)
sm.warp(LITH_HARBOR)
sm.dispose()
