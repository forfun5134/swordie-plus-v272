# 23192 [Verne Mine] A Surprising Gift - end
execfile("scripts/quest/_verne_mine.py")

from net.swordie.ms.constants import JobConstants

line(J, "#face0#Nice to meet you. As you have probably guessed, I am part of the Resistance of Edelstein. You can call me J.", True)
if JobConstants.isCygnusKnight(sm.getChr().getJob()):
    line(J, "#face0#I've been watching you ever since you came to Edelstein. I could tell you weren't Black Wing material, but still, I had to make sure you could be trusted.")
    line(J, "#face0#Judging from everything you've done so far, I'm now certain that you're someone we can trust.")
else:
    line(J, "#face0#I've been watching you ever since you came to Edelstein. I thought you might join the Black Wings... Turns out I couldn't be more wrong.")
    line(J, "#face0#I believe you're someone I can trust. I'd like to invite you to the Resistance hideout. Of course, if you reveal its location to the Black Wings, you'll live to regret it.")
    line(J, "#face0#But you're already working with the Black Wings. I doubt they'd even take you now, after all you've done.")
speak(J, BOX_CLOSEABLE)
if sm.sendAskYesNo("#face0#I heard a rumor you have something for us. If you want to hand it over, I'll send you straight to Resistance Headquarters.\r\n\r\n#b(If you accept, you will move to Resistance Headquarters.)#k"):
    sm.completeQuest(parentID)
sm.dispose()
