# 36523 Behind the Rumor (start): v265 job advancement by quest
from net.swordie.ms.ext import ServerHooks

BOX_CLOSEABLE = 36
BOX = 37
NEINHEART = 1541133
TEMPLE_OF_TIME = 993166434

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendNext("#face0#How long has it been? Long enough for you to grow stronger, I see.")
sm.sendSay("#face0##bOnly a few in the peerage could rival you now.#k")
sm.sendSay("#face0#But, if we might skip ahead to the #bpoint#k...")
sm.sendSay("#face0#We have a #bnew mission#k. A #brumor#k has been spreading through Maple World. They're saying #rEmpress Cygnus and her knights have betrayed Maple World and joined the Black Mage.#k Yes, of course it's nonsense.")
sm.sendSay("#face0#But the human mind is a malleable thing. No matter how absurd the story, if enough people discuss it together, they'll come to believe it eventually.")
sm.sendSay("#face0#We've done our best to trace the rumor's origins, and the first such stories came from places near the Temple of Time.")
sm.sendSay("#face0#Are you familiar with it? There are three doors inside, one of them aptly known as the #rGate to the Future#k. Perhaps someone looked through that gate, saw some bleak, hypothetical future, and confused it with reality.")
sm.sendSay("#face0#And that's where you come in. ")
sm.sendSay("#face0#Your mission is to visit the Temple of Time and pin down the source of this vile nonsense.")
sm.sendSay("#face0#These whispers are a threat to the Empress and all she stands for, and we must refute them.")
sm.sendSay("#face0#But the Temple of Time is a very dangerous place, even for most knights.")
sm.sendSay("#face0#Rather than risk our junior fellows, I've chosen two elites: you and #bEckhart#k.")
sm.sendSay("#face0#I've also called up one of our informants.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
if sm.sendAskAccept2("#face0#You will meet our informant #bDella#k at the Temple of Time's entrance. #bEckhart#k will meet you there as well. I ask that you leave at once.\r\n\r\n#b(* If you accept, you will move to the Temple of Time.)#k"):
    sm.sendNext("#face0#Good hunting.")
    if ServerHooks.isAutomated(chr):
        if chr.getJob() in (1111, 1211, 1311, 1411, 1511):
            sm.jobAdvance(chr.getJob() + 1)
            sm.startQuest(parentID)
            sm.completeQuestNoRewards(parentID)
        sm.dispose()
    sm.warp(TEMPLE_OF_TIME)
sm.dispose()
