# 68570 [Kanna] Summon Oni - start
execfile("scripts/quest/_dialogue.py")

ONI = 9402434
ASK_WHAT_HAPPENED = "#bThat's right. This is another world...another dimension, even.\r\n\r\n#L0##b Tell her what happened at Honnou-ji Temple.#l"


def oni(text, first=False):
    boxSpeaker(ONI, BOX, 1)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


def kanna(text):
    setSpeaker(SPEAKER_BOX, 0, BOX_FLIP, 1)
    sm.sendSay(text)


oni("#face2##fs24#Ayanokouji Kanna!!!\r\nHow dare you cut off our communion so suddenly! I thought you were dead!", True)
oni("#face6#You promised that we'd have fun fighting together!\r\nDo you know how long I've been waiting?! I've been bored out of my mind!")
kanna("#bYou haven't changed a bit, Oni. What a relief.")
oni("#face6#It's not a relief at all! Didn't you hear me say I was bored?!!!\r\n...Hm? Hang on...")
oni("#face2##fs24#Kanna... Why is your #bmana#k so weak?!!!")
oni("#face2#And this world... It isn't #bHinomaru#k, is it? The flow of #bmana#k is...different somehow.")
setSpeaker(SPEAKER_BOX, 0, BOX_FLIP, 1)
while sm.sendSay(ASK_WHAT_HAPPENED) != 0:
    pass
oni("#face5#Oh... I see... ", True)
oni("#face1#Hehehe... HAHAHA! So...the first one you summoned after regaining your mana was ME!!!")
oni("#face1#Kanna! I knew you knew I was the strongest! \r\n#bTengu#k...#bOrochi#k... They've got nothing on me! Ahahaha!!!")
oni("#face1#Good! I can't wait to rub it in their faces! \r\nWe've got to get you strong again so I can!")
kanna("Thank you, Oni. \r\nFor answering my call...and for worrying about me.")
oni("#face4#Hmph! You know how hard it is to find a good summoner?\r\nSo don't go dying on me, Kanna.")
kanna("Don't worry. I won't.")
oni("#face6#Ugh... Your voice so weak now! \r\nStop talking and focus on recovering first!")
oni("#face1#Anyway, speaking of strange worlds... I can't wait to see how many powerful enemies there will be!")
oni("#face1##fs24#I'll make this world tremble in fear at the very mention of my name! Ahahaha!!!")
sm.completeQuestNoCheck(parentID)
sm.dispose()
