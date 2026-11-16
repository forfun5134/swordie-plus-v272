# Portal script pt_ropeUp.
# Vertical Ship Railway, climbing the wire: the pups talk at each stop and the boarding record's ropetalk step counts up.
# pt_up1 shows nothing of its own.
from net.swordie.ms.connection.packet.field import FieldPacket
from net.swordie.ms.world.field.fieldeffect import FieldEffect

BOARDING = 33151
LEPI = 1540504
GUPI = 1540502
DOLPI = 1540503

if sm.getFieldID() == 350011420:
    if parentID == 2:
        sm.addPopUpSay(DOLPI, 2000, "Brother, do you remember Belle from the Resistance?", "")
        sm.addPopUpSay(GUPI, 2000, "Yeah, she called us chickens.", "")
        sm.addPopUpSay(DOLPI, 4000, "Yeahhhh. What a nasty attitude! At least get the species right.", "")
        sm.setQuestEx(BOARDING, "ropetalk", "2")
    elif parentID == 3:
        sm.addPopUpSay(DOLPI, 4000, "I've never understood chickens. They lay eggs and let people run off with them. Disgraceful!", "")
        sm.setQuestEx(BOARDING, "ropetalk", "3")
    elif parentID == 4:
        sm.addPopUpSay(DOLPI, 2000, "You know what I want? A hot bath.", "")
        sm.addPopUpSay(LEPI, 2000, "You know what I want? For you to stop talking.", "")
        sm.setQuestEx(BOARDING, "ropetalk", "4")
    elif parentID == 14:
        sm.addPopUpSay(DOLPI, 2000, "Do you remember Belle from the Resistance?", "")
        sm.addPopUpSay(LEPI, 2000, "We were just talking about her!", "")
        sm.addPopUpSay(DOLPI, 2000, "Oh? Um...", "")
        sm.setQuestEx(BOARDING, "ropetalk", "5")
    elif parentID == 5:
        sm.playSound("Sound/SoundEff.img/blackHeaven/explosion1d")
        chr.write(FieldPacket.fieldEffect(FieldEffect.tremble(500)))
        sm.addPopUpSay(LEPI, 2000, "What was that?", "")
        sm.addPopUpSay(DOLPI, 2000, "Gupi just-", "")
        sm.addPopUpSay(GUPI, 1000, "Nothing! I did nothing!", "")
        sm.setQuestEx(BOARDING, "ropetalk", "6")
sm.dispose()
