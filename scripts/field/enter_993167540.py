# Heliseum Reclamation HQ : Reclamation HQ Training Room (993167540): sparring with the Nova soldiers (38818 Military Might - More Soldier Sparring)
PISTON = 3001126
NOVA_SOLDIER = 3001130
BOX_FLIP = 45
BOX = 37
SPARRING_QUEST = 38818
COMMANDER_BARRACKS = 401000001

if not sm.hasQuest(SPARRING_QUEST) or sm.hasQuestCompleted(SPARRING_QUEST):
    sm.dispose()
sm.lockInGameUI(True, False)
piston = sm.sendNpcController(PISTON, -562, 108)
sm.showNpcSpecialActionByObjectId(piston, "summon", 0)
soldiers = []
for x in (-308, -172, -58, 47, 180):
    soldier = sm.sendNpcController(NOVA_SOLDIER, x, 156)
    sm.showNpcSpecialActionByObjectId(soldier, "summon", 0)
    soldiers.append(soldier)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1000)
sm.blind(False, 0, 0, 0, 0, 800)
sm.sendDelay(2000)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(PISTON)
sm.sendNext("#face0#You ask, I deliver! I brought the great one you asked to spar with. Don't embarrass yourself!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(NOVA_SOLDIER)
sm.sendSay("#face0##fnArial##fs25#Whoa!")
sm.flipNpcByObjectId(piston, True)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(PISTON)
sm.sendSay("#face0#We have even more people this time! Don't hold back! The soldiers' morale will get even higher!")
for soldier in soldiers:
    sm.setNpcAlphaByObjectId(soldier, 0, 100)
sm.lockInGameUI(False, True)
sm.setQuestEx(SPARRING_QUEST, "battle", "1")
sm.sendNpcController(piston, False)
for soldier in soldiers:
    sm.sendNpcController(soldier, False)
sm.warp(COMMANDER_BARRACKS)
sm.dispose()
