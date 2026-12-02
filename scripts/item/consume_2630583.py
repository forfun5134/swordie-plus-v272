# Home Recall Scroll (2630583, from Amy in [Home] A Place of Your Own): straight home. Not used up. The question is
# GMS's (GMS video), asked by the Maple Administrator (the item's spec/npc).
from net.swordie.ms.client.character.home import Home
# GMS (GMS 272.3): an accept/refuse box (type 17), box chat with the Maple Administrator portrait
sm.resetParam()
sm.setBoxChat()
sm.setParam(0x24)
sm.setInnerOverrideSpeakerTemplateID(9010000)
if sm.sendAskAccept2("#face0#Do you want to go home?"):
    Home.goHome(chr)  # before dispose(): dispose stops the script
    sm.dispose()
else:
    sm.dispose()
