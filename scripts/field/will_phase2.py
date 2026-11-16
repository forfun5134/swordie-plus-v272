# will_phase2, fieldId 450008250 (The Deep Mirror)
from net.swordie.ms.connection.packet.field import WillFieldPacket
from net.swordie.ms.constants import BossConstants
from net.swordie.ms.constants import FieldConstants
from net.swordie.ms.life.mob.skill import MobSkillID

mode = max(0, BossConstants.getWillMode(sm.getFieldID()))  # 0 Easy, 1 Normal, 2 Hard
fieldId = field.getId()
WILL = BossConstants.willP2(mode)

# Etc.wz/BossWill.img/Will
SECRET_WILL = BossConstants.willDummy(mode, 2, 1)   # For the attacks from the sky
BULLETS_WILL = BossConstants.willDummy(mode, 2, 2)
TRIGGER_BLOCK_PERCS = [50, 1]  # GMS sends 50% and 0.3%; the blocks here are whole percents

sm.spawnMob(WILL, 249, 215, BossConstants.willHp(mode, 2))
sm.spawnMob(SECRET_WILL, 0, 0, 1)
sm.spawnMob(BULLETS_WILL, 0, 0, 1)

sm.startWillTriggerTimer()
sm.startWillMoonlightMeter()

mob = field.getLifeByTemplateId(WILL)
mob.addBlockedSkill(MobSkillID.BossWillAttack, 8)

for blockPerc in TRIGGER_BLOCK_PERCS:
    mob.addHpTriggerBlockPerc(blockPerc)

field.broadcastPacket(WillFieldPacket.willTriggerBlockP2(TRIGGER_BLOCK_PERCS))