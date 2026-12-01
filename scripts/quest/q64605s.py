# 64605 [Home] A Brand New Home (start, Amy): off to Kenneth's. Lines, faces and the guide arrow to the house's door
# (out00) from a GMS 272.3 packet capture (2026-11-21, recording-03). In the square Amy and Alvin follow you to the
# goKenneth portal (field/enter_871000000), which leads to the visit (field/enter_871000014).
from net.swordie.ms.connection.packet.field import ScenePacket
ALVIN = 9400921
AMY = 9400920

# Dialogue exactly as GMS sends it: NPC lines are box chat with param 0x25 and the portrait NPC as the inner speaker,
# the player's lines param 0x39. The texts carry GMS's own #face# and #b codes.
def npc_line(portrait, text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x25)
    sm.setInnerOverrideSpeakerTemplateID(portrait)
    return sm.sendNext(text)

def me(text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x39)
    return sm.sendNext(text)

def alvin(text):
    return npc_line(ALVIN, text)

def amy(text):
    return npc_line(AMY, text)

me("#bAlvin! Amy! Did you hear what Kenneth said? ")
me("#bDoes that mean you could build a bigger house for me? ")
amy("#face3##h0#... Why are your eyes twinkling like that...? ")
alvin("#face1#I only heard bits and pieces, but if you want a bigger house, Kenneth would be the one to talk to. ")
amy("#face1#His house is always open to residents. You should go stop by. ")
me("#bYou mind coming with me? ")
alvin("#face2#Not at all! ")
amy("#face2#As long as I'm compensated for my time! Haha...seriously, though. ")
alvin("#face1#Ignore her, #h0#. Shall we go now?")
sm.startQuest(parentID)
sm.getChr().write(ScenePacket.navigationToPortal(sm.getFieldID(), "out00"))
sm.dispose()
