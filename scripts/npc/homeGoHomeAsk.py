# The [Go Home] key / button asking first (Home.requestTransferTo):
# - during [Home] Home Sweet Home (64591) and on the Construction Site during a rebuild, the Maple Administrator
#   (footage 2026-11-21; GMS packet capture 2026-11-21: accept/refuse box, type 17, param 0x24, his portrait)
# - with a caretaker, the caretaker (GMS 272.3 packet capture gms-20261122-094643: same box with Amy's portrait,
#   "#face1#Do you want to go home?", after the session value HousingTargetID)
from net.swordie.ms.client.character.home import Home
HOME_SWEET_HOME = 64591
manager = Home.caretakerOf(chr)
caretaker = manager != 0 and not sm.hasQuest(HOME_SWEET_HOME) and chr.getFieldID() != Home.CONSTRUCTION_SITE
sm.resetParam()
sm.setBoxChat()
sm.setParam(0x24)
sm.setInnerOverrideSpeakerTemplateID(manager if caretaker else 9010000)
if sm.sendAskAccept2("#face1#Do you want to go home?" if caretaker else "#face0#Do you want to go home?"):
    Home.goHome(chr)  # before dispose(): dispose stops the script
    sm.dispose()
else:
    sm.dispose()
