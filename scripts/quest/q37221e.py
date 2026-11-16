# Lethe story: [Lethe] Untold Influence. End
from net.swordie.ms.connection.packet.field import ScenePacket
execfile("scripts/quest/_lethe_story.py")
STORY_EXP = 3747
BRUCE_SCENE = 3007145
QUEST_37221 = 37221

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(BRUCE_SCENE)
sm.sendNext("#face0#Ah, you're back. Was there something else?")
sm.sendSay("#face0#Hm? Take another look at the rocks? But I've barely had time to take preliminary readings, I doubt anything has changed.")
sm.lockInGameUI(True, False)
sm.getChr().write(ScenePacket.illustrationShow("00", "Effect/Direction48.img/lethe/illust/3/1", True, 0, 0, 0, 1000, False, -1, 255))
sm.sendDelay(1200)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(BRUCE_SCENE)
sm.sendNext("#face0#Woah... There isn't any trace of that unusual magic left! These rock fragments are just like the ones we procured before the wolves showed up!")
sm.sendSay("#face0#Astounding. You're not some run-of-the-mill explorer, are you? You have my sincere thanks.")
sm.sendSay("#face0#Please tell Athena Pierce of this. Actually--let me write you a letter. One moment...")
sm.getChr().write(ScenePacket.illustrationRemove("00", 1000))
sm.sendDelay(1200)
sm.lockInGameUI(False, True)
sm.completeQuest(QUEST_37221)
sm.giveExp(STORY_EXP)
sm.setQuestEx(QUEST_37221, "exp", "give")
