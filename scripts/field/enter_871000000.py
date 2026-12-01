# Querencia Town Square (871000000) onUserEnter. From GMS 272.3 packet captures (2026-11-21, recording-03): on every
# entry GMS summons Trudy (9400926) and Kitty (9400927) by the bakery; during [Home] Housewarming Party Prep (64597)
# Amy follows you as a partner, and during [Home] A Brand New Home (64605) Amy and Alvin do, with the guide arrow to
# the goKenneth portal.
from net.swordie.ms.connection.packet.field import ScenePacket
TRUDY = 9400926
KITTY = 9400927
AMY_ACTOR = 9400928
ALVIN_ACTOR = 9400929
PARTY_PREP = 64597
BRAND_NEW_HOME = 64605
# GMS's ids for the two partners (the same in every capture)
AMY_PARTNER = 80011836
ALVIN_PARTNER = 80011837

for npc, x in ((TRUDY, 500), (KITTY, 600)):
    if sm.getNpcObjectIdByTemplateId(npc) == 0:
        sm.spawnNpcGetObjectId(npc, x, 300, False)
        sm.showNpcSpecialActionByTemplateId(npc, "summon")
if sm.hasQuest(PARTY_PREP):
    sm.getChr().write(ScenePacket.partner(AMY_ACTOR, AMY_PARTNER))
elif sm.hasQuest(BRAND_NEW_HOME):
    sm.getChr().write(ScenePacket.partner(AMY_ACTOR, AMY_PARTNER))
    sm.getChr().write(ScenePacket.partner(ALVIN_ACTOR, ALVIN_PARTNER))
    if sm.getQRValue(BRAND_NEW_HOME, "chk") != "1":
        sm.getChr().write(ScenePacket.navigationToPortal(871000000, "goKenneth"))
sm.dispose()
