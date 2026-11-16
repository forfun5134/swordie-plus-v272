# Lethe story: [Lethe] An End to Gray Days. End: the safe is sealed
from net.swordie.ms.connection.packet.field import ScenePacket
from net.swordie.ms.world.field.fieldeffect import FieldEffect
from net.swordie.ms.world.field.fieldeffect import IllustrationLayer
execfile("scripts/quest/_lethe_story.py")
SAFE = 3007114
QUEST_37211 = 37211
MAP_301080000 = 301080000

sm.lockInGameUI(True, False)
npc = sm.getNpcObjectIdByTemplateId(SAFE)
sm.showNpcSpecialActionByObjectId(npc, "summon", 0)
sm.getChr().write(ScenePacket.illustrationShow("00", "Effect/Direction48.img/lethe/effect/0", False, 0, -60, 0, 0, FieldEffect.npcOrigin(npc), False, IllustrationLayer.DEFAULT, 1, 255))
sm.sendDelay(2000)
sm.sendDelay(1000)
sm.lockInGameUI(False, True)
sm.completeQuest(QUEST_37211)
sm.setQuestEx(HINT_RECORD, "14", "h0")
sm.warp(MAP_301080000)
