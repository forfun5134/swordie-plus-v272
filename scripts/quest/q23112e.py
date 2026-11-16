# 23112 Surl's Request 1 - end
execfile("scripts/quest/_edelstein_resistance.py")

line(CLAUDINE, "#face2#Hm? I don't have a mission for you. Oh, #p2152010# sent you because he needs help? Explain what is going on. ", True)
quiz(CLAUDINE, CLAUDINE_RESISTANCE, "#face2#And to be clear, you don't need to use code words down here.\r\n#b#L0# He said he needs to take a nap. #l\r\n#L1# He says he needs to get supplies. #l\r\n#L2# He says he needs to prepare for a dance. #l", 1,
     {0: "#face2#Hm, do you remember what the word 'nap' refers to? I told you the last time we talked, remember?",
      2: "#face2#Dance... Dance... What does that code word mean? Do you remember?"}, BOX_CLOSEABLE_WIDE)
quiz(CLAUDINE, CLAUDINE_RESISTANCE, "#face2#That's true. We need him to provide us with more supplies eventually, but it is too soon for #p2152010# to make a move.\r\n#b#L0# The Black Wings are watching him closely. #l\r\n#L1# The roaches are watching him closely. #l\r\n#L2# The roaches are dancing too aggressively. He's freaking out. #l", 0, {}, BOX_CLOSEABLE_WIDE)
line(CLAUDINE, "#face2#Yes, the Black Wings are still watching #p2152010#, according to my analysis of the #t4000598#, at least... ", True)
line(CLAUDINE, "#face2#But #p2152010# probably decided to make a move anyway because he's worried we don't have enough supplies. I guess we'll have to do something about that.")
finish(parentID)
line(CLAUDINE, "#face8#How do you think the Resistance has survived as long as it has? We are masters of transformation and disguise!", True)
line(CLAUDINE, "#face8#We #btransform into someone else to provide alibis for each other#k. That's why we haven't been discovered yet.")
line(CLAUDINE, "#face8#Our transformation potions are unbeatable. All it takes are a few simple ingredients.")
line(CLAUDINE, "#face8#I'll whip you up a #r#p2152010# transformation potion#k then. Please talk to me again in a moment.")
sm.dispose()
