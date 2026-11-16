# Lionheart Castle Von Leon Entrance
from net.swordie.ms.constants import BossConstants, FieldConstants
from net.swordie.ms.enums import BossCooldown

STATUE = 2161005
AUDIENCE_ROOM_CORRIDOR = 211070000
BOX_OVERRIDE = 4

if FieldConstants.isVonLeonField(sm.getFieldID()):
    sm.setSpeakerType(3)
    sm.setSpeakerID(0)
    sm.setParam(BOX_OVERRIDE)
    sm.setColor(0)
    sm.setInnerOverrideSpeakerTemplateID(STATUE)
    if sm.sendAskYesNo("Would you like to finish the challenge and exit the Audience Room?"):
        sm.warpInstanceOut(AUDIENCE_ROOM_CORRIDOR, 0)
else:
    sm.setSpeakerID(9000212)
    sm.sendNext("#e<Boss:Von Leon>#n \r\n Are you brave enough to face Von Leon?#b\r\n \r\n"
                    "#L0#Apply to enter Von Leon expedition.#l\r\n")
    response = sm.sendNext("#e<Boss:Von Leon>#n \r\n Select a mode. \r\n \r\n"
                                "#L0#Easy(Level 125+) #l \r\n"
                                "#L1#Normal (Level 125+) #l \r\n"
                                "#L2#Hard (Level 125+) #l \r\n")
    if response == 0:
        if sm.getParty() is None:
            sm.createSoloParty()

        if not sm.isPartyLeader():
            sm.sendSayOkay("Please have your party leader enter if you wish to face Von Leon.")
        elif sm.checkParty(BossCooldown.VonLeonEasy, 125):
            sm.setNextInstanceDeathCount(BossConstants.VON_LEON_DEATHCOUNT)
            sm.warpInstanceIn(BossConstants.VON_LEON_EASY_FIELDID, 0, True)
            sm.setInstanceTime(BossConstants.VON_LEON_TIME)
            sm.setBossCooldown(BossCooldown.VonLeonEasy)

    elif response == 1:
        if sm.getParty() is None:
            sm.createSoloParty()

        if not sm.isPartyLeader():
            sm.sendSayOkay("Please have your party leader enter if you wish to face Von Leon.")
        elif sm.checkParty(BossCooldown.VonLeon, 125):
            sm.setNextInstanceDeathCount(BossConstants.VON_LEON_DEATHCOUNT)
            sm.warpInstanceIn(BossConstants.VON_LEON_NORMAL_FIELDID, 0, True)
            sm.setInstanceTime(BossConstants.VON_LEON_TIME)
            sm.setBossCooldown(BossCooldown.VonLeon)

    elif response == 2:
        if sm.getParty() is None:
            sm.createSoloParty()

        if not sm.isPartyLeader():
            sm.sendSayOkay("Please have your party leader enter if you wish to face Von Leon.")
        elif sm.checkParty(BossCooldown.VonLeonHard, 125):
            sm.setNextInstanceDeathCount(BossConstants.VON_LEON_DEATHCOUNT)
            sm.warpInstanceIn(BossConstants.VON_LEON_HARD_FIELDID, 0, True)
            sm.setInstanceTime(BossConstants.VON_LEON_TIME)
            sm.setBossCooldown(BossCooldown.VonLeonHard)
