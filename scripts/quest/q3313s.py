# 3313 [Magatia's Secret] Destroy the Roid
RUSSELLON = 2111009
LAB_AREA_C_1 = 261020300

sm.setSpeakerType(4)
sm.setSpeakerID(RUSSELLON)
sm.sendNext("Come to think of it, #o3110302# is plenty strong, which should have made it hard for you to acquire the leaves. Something doesn't seem right... you are much, much more powerful than other alchemists we have here. How can someone who's been conducting experiments for such a short period of time be so strong...?")
sm.sendSay("Hmm, well that doesn't matter. (It's a good opportunity, in fact...) Maybe... someone like you can slay #o5110301#, no? Alcadnos spent a long time building #o5110301#, and although they aren't created for battle purposes, they are plenty strong enough... but I think you're more than capable of beating them. What do you think? Are you interested??")
if sm.sendAskAccept2("Then go there and defeat #r15 #o5110301##k. It's hard to find someone that strong in #m261000000#, so I am excited to see what you can do. I'll be here waiting...\r\n\r\n#b#e(If you accept, you'll travel there immediately.)#n#k"):
    sm.startQuest(parentID)
    sm.warp(LAB_AREA_C_1)
sm.dispose()
