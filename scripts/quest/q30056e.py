# 30056 [Mushroom Castle] Return of the Prime Minister
MIKHAIL = 1302011
HEAD_SECURITY_OFFICER = 1302007
VIOLETTA = 1302001


def say(npc, text):
    sm.setSpeakerType(4)
    sm.setSpeakerID(npc)
    sm.setParam(32)
    sm.setColor(1)
    sm.sendNext(text)


say(MIKHAIL, "W-what? The P-p-p-prime Minister is back?! I hope he's not planning to overthrow the king again... We must bring him in before he gets... huh? You mean THAT guy? You must be crazy, he looks completely different. He's not the Prime Minister. ")
say(HEAD_SECURITY_OFFICER, "I guess they share a bit of a resemblance, their colors and height... I've heard that sometimes mushrooms look identitcal to humans.")
say(VIOLETTA, "The Prime Minister is back?! What is the Head Security Officer doing, then? He should arrest him right awa... wait, are you talking about that mushroom with a mole? Are you kidding me? No way.")
sm.completeQuest(parentID)
sm.dispose()
