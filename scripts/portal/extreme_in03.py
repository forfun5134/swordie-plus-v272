# Monster Park Extreme (951000000 portal in03), also run by the Extreme window's Enter (USER_RUN_SCRIPT 99, fromWindow).
# Lv. 260+, party of 1-4, one clear per character and two per world each week.
# The v272 client opens no Extreme window from MONSTER_PARK_RESULT (0x142a6e0c0 reads only window 1), so the portal asks.
# GMS: Enter without a party gets Spiegelmann's party question; Accept makes the party and warps in, no other reply.
from net.swordie.ms.client.character import MonsterParkExtreme
from net.swordie.ms.life.npc.NpcScriptInfo import Param

SPIEGELMANN = 9071000
NPC_SPEAKER = 3

try:
    from_window = fromWindow
except NameError:
    from_window = False

sm.setSpeakerType(NPC_SPEAKER)
sm.setParam(Param.OverrideSpeakerID.getVal())
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
if chr.getParty() is None:
    if sm.sendAskYesNo("#r#eYou need to be in a party of 1-4 to #n#kproceed with the investigation.\r\n"
                       "Do you want to create a party and proceed with the investigation?\r\n"
                       "#b(Accept to create a party.)#k"):
        # a party may have been joined while the question was open
        block = MonsterParkExtreme.getEntryBlock(chr)
        if block is not None:
            sm.sendSayOkay(block)
        elif chr.getParty() is not None:
            MonsterParkExtreme.enter(chr)
        else:
            party = sm.createSoloParty()
            party.setBossSolo(False)  # GMS keeps this party after the run, unlike a boss entry's solo party
            if not MonsterParkExtreme.enter(chr):
                party.disband(False)
else:
    block = MonsterParkExtreme.getEntryBlock(chr)
    if block is not None:
        sm.sendSayOkay(block)
    elif from_window or sm.sendAskYesNo("#e<Monster Park Extreme>#n\r\n\r\nLevel 260+, a party of 1 to 4. Enter now?"):
        MonsterParkExtreme.enter(chr)
sm.dispose()
