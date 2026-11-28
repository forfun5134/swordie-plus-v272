# Lethe story (993299706): the vargr's tale of the raid on the Golem's Temple; [Lethe] Lupine Lament starts when it ends
from net.swordie.ms.connection.packet.field import ScenePacket
execfile("scripts/quest/_lethe_story.py")
HATI = 3007132
QUEST_37223 = 37223
BOWMAN_INSTRUCTIONAL_SCHOOL = 100000201
BLACKOUT_LAYER = "dir1"
HIT_LAYER = "eff"
BLACKOUT_Z = -1073469824
HIT_Z = -1073469724
HIT = "Skill/19210.img/skill/192101000/hit/0"

if not (sm.hasQuestCompleted(37222) and not sm.hasQuest(37223) and not sm.hasQuestCompleted(37223)):
    sm.dispose()
sm.changeBGM("Bgm00/Silence", 0, 0)
sm.lockInGameUI(True, False)
sm.getChr().write(ScenePacket.memoryOpen(BLACKOUT_LAYER, BLACKOUT_Z))
sm.getChr().write(ScenePacket.memoryOpen(HIT_LAYER, HIT_Z))
sm.getChr().write(ScenePacket.illustrationShowOnMemory(BLACKOUT_LAYER, BLACKOUT_Z, BLACKOUT_LAYER, "Map/Effect2.img/BlackOut", 0, 0, -1))
sm.sendDelay(800)

for i, (sound, x, y) in enumerate([("Hit", 100, -100), ("Hit1", -200, 100), ("Hit", 300, 150)]):
    sm.playSound("Sound/Skill.img/192101000/%s/0" % sound, 100)
    sm.getChr().write(ScenePacket.illustrationShowOnMemory(HIT_LAYER, HIT_Z, "%02d" % i, HIT, x, y, 1))
    sm.sendDelay(500)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(HATI)
voice("195")
sm.sendNext("#face0#When we reached the mushmom's fortress, we charged in straight away!")
voice("196")
sm.sendSay("#face0#We were in their defenses before they realized anything was happening, just like you taught us in Tynerum!")
voice("197")
sm.sendSay("#face0#Oh, you would have been so proud of us, Packmaster! You would have called us good boys, and pet our bellies! And I need not remind you that mine is the softest, if you want to try it now!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(lethe())
voice("198")
sm.sendSay("#face0#Later perhaps.\r\nNow speak of your battle with the Mushmom.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(HATI)
voice("199")
sm.sendSay("#face0#Mmm... That's the thing... With Freki's nose plugged up, and in the excitement of our beautiful charge...")
sm.changeBGM("Bgm38/LifeIsComedy", 0, 0)
sm.getChr().write(ScenePacket.illustrationShow("00", "Effect/Direction48.img/lethe/illust/4", True, 0, 0, 0, 1000, False, -1, 255))
sm.sendDelay(1200)
voice("200")
sm.sendNext("#face0#We didn't realize that we weren't in the mushmom's palace at all! We'd attacked a place called the Golem's Temple!")
voice("201")
sm.sendSay("#face0#And I guess there was a mortal living there, or something? A researcher who was studying the golems...or something?")
voice("202")
sm.sendSay("#face0#And someone might have...chewed up his research notes...because they were hungry, or something?")
sm.getChr().write(ScenePacket.illustrationRemove("00", 1000))
sm.sendDelay(1200)
voice("203")
sm.sendNext("#face0#But really, Packmaster--we were provoked! The golems surrounded us and didn't even consider submitting!")
voice("204")
sm.sendSay("#face0#And, after we attacked, a bunch of Golem dust got in my fur! And instead of letting me take a bath, the barbarian who caught us tied us up!")
sm.blind(True, 255, 0, 0, 0, 500, 2)
sm.sendDelay(500)
sm.lockInGameUI(False, True)
sm.startQuest(QUEST_37223)
sm.setQuestEx(QUEST_37223, "dummy", "1")
sm.warp(BOWMAN_INSTRUCTIONAL_SCHOOL)
