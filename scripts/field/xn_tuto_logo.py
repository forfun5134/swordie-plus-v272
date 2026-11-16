# Map ID :: 931060089
# Hidden Street : Logo
# GMS asks SKIP or PLAY here, as the new Xenon arrives (Xenon 2.txt 18:51:20.470)
SECRET_PLAZA = 310010000
EDELSTEIN_OUTSKIRTS_1 = 931050900

if sm.askTutorialSkip(SECRET_PLAZA):
    sm.warp(SECRET_PLAZA)
else:
    sm.curNodeEventEnd(True)
    sm.setTemporarySkillSet(0)
    sm.setInGameDirectionMode(True, True, False, False)
    sm.hideUser(True)
    sm.giveSkill(30021238, 1, 1)
    sm.sendDelay(100)

    sm.reservedEffect("Effect/Direction12.img/XenonTutorial/SceneLogo")
    sm.sendDelay(6300)

    sm.warp(EDELSTEIN_OUTSKIRTS_1, 0)
