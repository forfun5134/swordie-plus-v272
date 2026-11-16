# 993167680 Nameless Forest : Path to City Center: Edea's magical surprise ends [Heliseum] Edea's Magical Surprise (38832).
from net.swordie.ms.connection.packet.field import ScenePacket

EDEA_NPC = 3001148
EDEA = 3001125
BOX = 37
DOWNTOWN_ENTRANCE = 401040001
SURPRISE_QUEST = 38832
EXP_REWARD = 1927725

if sm.hasQuestCompleted(SURPRISE_QUEST) or not sm.hasQuest(SURPRISE_QUEST):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0, 2)
edea = sm.sendNpcController(EDEA_NPC, 355, -49)
sm.showNpcSpecialActionByObjectId(edea, "summon", 0)
sm.zoomCamera(0, 1400, 0, 40, 135)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(EDEA)
sm.sendNext("#face0#Good work. Thanks to you, most of the Specters have entered the valley. I'll handle it from here. I've been saving my magical power for this.")
sm.sendSay("#face0#So, my magical surprise begins now.")
sm.playSound("Sound/SoundEff.img/cernium3/metaSpine", 100)
sm.blind(True, 255, 0, 0, 0, 0, 800)
sm.getChr().write(ScenePacket.spineScene("005", "Effect/Direction38.img/helisium_2023/spine/1/skeleton", "animation", 0, 0))
sm.sendDelay(3000)
sm.playSound("Sound/SoundEff.img/enheimDefence/shooter_fire", 100)
sm.sendDelay(5500)
sm.lockInGameUI(False, True)
sm.completeQuest(SURPRISE_QUEST)
sm.giveExp(EXP_REWARD)
sm.warp(DOWNTOWN_ENTRANCE)
sm.dispose()
