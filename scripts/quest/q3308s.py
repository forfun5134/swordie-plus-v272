# 3308 [Magatia's Secret] Getting in the Way of Alcadno
BEDIN = 2111008
LAB_AREA_A_1 = 261020100

sm.setSpeakerType(4)
sm.setSpeakerID(BEDIN)
sm.sendNext("Hey, aren't you the rookie alchemist that helped me make the Mana Rock the other day? What are you working on these days...? If you aren't that busy, then do you want to help out on this project? What? You want to know what this project is? Well... it's a secret, so I'll tell you only if you promise me you'll do it.")
sm.sendSay("You may be a rookie, but you know the basics, right? That Zenumist and Alcadno aren't really friendly. That's why... I was wondering if we can do something that will really irk them. Hahaha... sounds like fun, no? ")
if sm.sendAskAccept2("Go to the basement of the Alcadno Society building, and you'll see a bunch of devices the Alcadnos made. They are called #r#o5110300##k... Our 'job' is to destroy about #r20#k of them. Oh, to see the look on those Alcadnos's faces, hahaha...\r\n#b(If you accept, you'll travel there immediately.)#k"):
    sm.startQuest(parentID)
    sm.warp(LAB_AREA_A_1)
sm.dispose()
