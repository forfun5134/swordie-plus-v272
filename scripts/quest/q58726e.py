# 58726 [Mushroom Shrine Tales] Kino Konoko's Little Sister - end
execfile("scripts/quest/_dialogue.py")

TAKENO_KONOKO = 9112002
TAKENO = 9111001
LANTERN_KEYS = ["map7", "map8", "map9", "map10"]
CLEAR_EXP = 5377700
SENDING_OF_SPIRITS_MAP = 800020012


def takeno(text, first=False):
    setSpeaker(SPEAKER_NPC, TAKENO_KONOKO, BOX, 1)
    sm.setInnerOverrideSpeakerTemplateID(TAKENO)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


left = 0
for key in LANTERN_KEYS:
    if sm.getQuestEx(parentID, key) != "1":
        left += 1
takeno("#face0#Oh! Have you finished placing the incense?", True)
if left > 0:
    takeno("#face0#Um... There's still #b%d#k left. Please take this more seriously." % left)
    sm.dispose()
sm.completeQuest(parentID)
sm.showClearStageExpWindow(CLEAR_EXP)
takeno("#face0#Ah, done placing the incense?")
takeno("#face0#Then... let's begin.")
sm.warp(SENDING_OF_SPIRITS_MAP)
sm.dispose()
