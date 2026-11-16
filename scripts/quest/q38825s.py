# 38825 [Heliseum] Trust Matters
TONERO = 3001004
COMMANDER_BARRACKS = 401000001

sm.setSpeakerType(4)
sm.setSpeakerID(TONERO)
sm.sendNext("I don't know if you know this, but I've been meaning to do business with the Nova for a long time. It could be profitable in many ways. You know why?")
sm.sendSay("Well, the Nova are no small population. After Magnus took control of Heliseum, trade with the outside world was cut off. It's #bvery good to enter a market without competitors#k.")
sm.sendSay("The situation is quite advantageous. The longer the war with Magnus continues, the more time there is to take advantage by providing military supplies.")
sm.sendSay("If the Nova reclaim Heliseum? Well, that has its advantages too, because Heliseum will need a lot of supplies.")
sm.sendSay("It doesn't matter to me which way things go. I just want to make money. I thought I needed to create a trade route. But... I'm changing my mind on that a bit.")
sm.sendSay("Honestly, I thought reclaiming Heliseum would be impossible against such a strong opponent. Even if Magnus is defeated, who's gonna defeat #rGerand Darmoor#k?")
sm.sendSay("But if there are many others as strong as you... maybe I'm wrong. In that case, it'd#b be better to make a deal assuming the reclamation is going to happen#k.")
sm.sendSay("Was I being too frank? I'm being honest to earn your trust, which is the glue of any trade. You see, I want to prove myself to you now, so we can make a lot of deals in the future.")
if sm.sendAskAccept2("Anyway, that's enough talk for now. I've got your #bamplifier#k right here. I look forward to doing business with you again very soon. Oh, and do me a favor would you? Put in a good word for me with #bEdea#k.\r\n\r\n#e#r* If you accept, you will move to the relevant field.#k"):
    sm.startQuest(parentID)
    sm.warp(COMMANDER_BARRACKS)
sm.dispose()
