# 23191 [Verne Mine] Those Who Resist - end
execfile("scripts/quest/_verne_mine.py")

from net.swordie.ms.constants import JobConstants

if JobConstants.isCygnusKnight(sm.getChr().getJob()):
    line(CLAUDINE, "#face1#So you've finally made it here, #h0#...", True)
    line(CLAUDINE, "#face1#You already know that the Resistance does not welcome the Cygnus Knights. However...")
    line(CLAUDINE, "#face2#Maybe it's time we had a change of heart. I don't know if I can call you friends, but...maybe the Cygnus Knights aren't our enemies.")
    line(CLAUDINE, "#face2#You helped the former Council President, Albert, and safely brought back Von. You have my sincere thanks.")
    line(CLAUDINE, "#face2#But for you to come all the way here... Do you have something you wish to discuss with us?")
    line(0, "I've got information for you. Information on the #rBlack Wings#k. I found it in the mines.", param=BOX_THOUGHT)
    line(CLAUDINE, "#face1#...!")
    line(CLAUDINE, "#face2#This is intelligence...from Gabrielle? Information about the Black Wings... I'll have the Resistance instructors review this right away.")
else:
    line(CLAUDINE, "#face2#Welcome, #h0#. We've been expecting you. We are the #bResistance#k, a secret organization dedicated to fighting the Black Wings. This is our hideout.", True)
    line(CLAUDINE, "#face2#I'd like to thank you for assisting Former Council President Albert and for safely bringing back Von. You risked venturing into Black Wing territory, and I'm glad to see you returned unharmed.")
    line(0, "I've got information for you. Information on the #rBlack Wings#k. I found it in the mines.", param=BOX_THOUGHT)
    line(CLAUDINE, "#face1#...!")
    line(CLAUDINE, "#face1#...! This is...impressive work. Anything that gives us a glimpse into the Black Wings's plans can give us an edge.")
    line(CLAUDINE, "#face2#I'll have the Resistance instructors take a look. Thank you very much.")
if sm.completeQuest(parentID):
    sm.consumeItem(4037289)
    sm.giveExp(481409)
    if not JobConstants.isResistance(sm.getChr().getJob()):
        sm.setQRValue(23191, "quest", "1")
sm.dispose()
