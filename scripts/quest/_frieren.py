# Frieren: Beyond Journey's End collaboration story (quests 68299 on): shared by its quest and field scripts (execfile).

execfile("scripts/quest/_dialogue.py")

ELWIN = 9402377
FRIEREN = 9402378
FERN = 9402379
STARK = 9402380
GRIMOIRE_START = 9402376
GRIMOIRE_END = 9402375
PLAYER = 0
LIBRARY_RETURN_MAP = 101000003
FRIEREN_SPELL_COLLECTION = 68299
EMOTION = "Effect/OnUserEff.img/emotion/"
EXCLAMATION_BALLOON = "Effect/OnUserEff.img/emotionBalloon/exclamation3"
SOUND = "Sound/SoundEff_collabo.img/2025collabo/"


def say(speaker, text, first=False):
    sm.setSpeakerType(SPEAKER_BOX)
    sm.setColor(1)
    if speaker == PLAYER:
        sm.setParam(BOX_FLIP)
        sm.setInnerOverrideSpeakerTemplateID(0)
    else:
        sm.setParam(BOX)
        sm.setInnerOverrideSpeakerTemplateID(speaker)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


def play(sound):
    sm.playSound(SOUND + sound)


def emote(name):
    sm.avatarOriented(EMOTION + name)
