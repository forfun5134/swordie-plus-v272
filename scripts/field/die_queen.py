from net.swordie.ms.connection.packet import NpcPool

CHAOS_JOYOUS = 8920001
FEDRIC_DE_BLANC = 1064011

isChaos = 8920000 <= mob.getTemplateId() <= 8920003
chestMob = 8920006 if isChaos else 8920106

for chr in field.getChars():
    qm = chr.getQuestManager()
    if chr.hasQuestInProgress(30011):
        qm.completeQuest(30011) # [Root Abyss] Defeat the Third Seal Guardian
if mob.getTemplateId() == CHAOS_JOYOUS:
    fedric = sm.spawnNpcGetObjectId(FEDRIC_DE_BLANC, 401, 99, False)
    if fedric:
        field.broadcastPacket(NpcPool.npcSetSpecialAction(fedric, "summon", 0, False))
sm.spawnMobAppearing(chestMob, 41 if isChaos else 60, 135, 1) # treasure chest, GMS spot and effect
