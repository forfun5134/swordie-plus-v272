# Bandits! - Fox Hill : Fox Mountain (800023400)
CLIMBING_FOX_MOUNTAIN = 58758
BOX = 37
IZUNA = 9111007
BOX_FLIP = 57
IBARAKI = 9111002
FIELD_FOX = 9400068
NIGHT_FOX = 9400069
FOXES = ((FIELD_FOX, 11), (NIGHT_FOX, 9))

if sm.hasQuestCompleted(CLIMBING_FOX_MOUNTAIN):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(IZUNA)
sm.sendNext("#face2#Ahh! It's Fox Bandits !")
sm.sendDelay(1500)
sm.sendNext("#face2#We've got to take them out now!")
sm.setParam(BOX_FLIP)
sm.sendSay("They really don't seem interested in us. Can't we just pass them by?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(IZUNA)
sm.sendSay("#face2#You can't do that! Our relations with the Humans have gone sour because of those Fox Yokai's incessant pranking. This is an opportunity to teach them a lesson!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(IBARAKI)
sm.sendSay("#face2#Jeez. Izuna is scarier than she looks.")
sm.lockInGameUI(False, True)
field = chr.getField()
for mob, count in FOXES:
    for i in range(count):
        pos = field.getRandomPosOnWalkableFoothold(30, False)
        sm.spawnMob(mob, pos.getX(), pos.getY())
sm.dispose()
