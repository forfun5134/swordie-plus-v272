# 64598 [Home] Miranda's Shop (end, Miranda): after buying the clock (2671002) in her shop. Lines, faces and the guide
# arrow to the square's goHome portal from a GMS 272.3 packet capture (2026-11-21, recording-03). Without the clock,
# in the inventory or already moved to the Home (furnishing storage or placed), she opens the shop again so it can still
# be bought (not captured: GMS's Quest.wz asks for nothing but the talk).
from net.swordie.ms.client.character.home import Home
from net.swordie.ms.connection.packet.field import ScenePacket
AMY = 9400920
MIRANDA = 9400924
SHOP = 9400952
CLOCK = 2671002
TOWN_SQUARE = 871000000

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

def amy(text):
    return npc_line(AMY, text)

def miranda(text):
    return npc_line(MIRANDA, text)

if not sm.hasItem(CLOCK) and not Home.hasFurnishing(sm.getChr(), CLOCK):
    sm.openShop(SHOP)
else:
    miranda("#face0#What do you think? ")
    me("#bHmm... ")
    amy("#face1#Miranda! The way you captured the natural beauty of wood is incredible! You're becoming a real master of "
        "design. ")
    miranda("#face1#Hah... (Is she staring at me?) ")
    me("#b...Very nice! ")
    miranda("#face0#Check back often, I might have some new offerings for you. ")
    me("#bThank you! I'll see you again next time! ")
    amy("#face1##h0#, let's go back to your place.")
    sm.completeQuestNoRewards(parentID)
    sm.getChr().write(ScenePacket.navigationToPortal(TOWN_SQUARE, "goHome"))
    sm.showQuestCompleteEffect()
sm.dispose()
