# 65851 [Ranmaru] Call of Princess Sakuno: Stop Mori Ranmaru! - end
execfile("scripts/quest/_dialogue.py")

SANADA_YUKIMURA = 9130145


def you(text, first=False):
    setSpeaker(SPEAKER_BOX, 0, BOX_THOUGHT, 1)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


def sanada(text):
    boxSpeaker(SANADA_YUKIMURA, BOX_CLOSEABLE, 1)
    sm.sendSay(text)


you("I've heard some guy named #b#p9130090##k was up here causing a ruckus.", True)
sanada("#face0#I don't know what that devil is up to. It is possible he hopes to open the link to the Demon Realm, but without #b#p9130021##k, it seems impossible.")
you("He's probably just leeching off of more powerful people and mixed up in a shabby, poorly thought-out plan he couldn't possibly understand.")
sanada("#face0#He may be young, but his power and knowledge are great. Oda doesn't pick dunces to lead his men.")
you("He's nothing more than a child with a sharp stick. I'll show him what real power is.")
sanada("#face0#Sounds like you two have a looong history. Maybe some hugs, or overly-personal conversations in there somewhere?")
you("(You imagine what he would look like as a rug.)\r\nWe do NOT have a relationship.")
sanada("#face0#Yikes, sorry I'm not a princess. You're way more forgiving to her.")
sanada("#face0#Okay, #b#p9130090##k is inside. Stand strong!")
sm.completeQuest(parentID)
sm.dispose()
