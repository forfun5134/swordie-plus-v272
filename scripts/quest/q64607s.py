# 64607 [Home] A Whole Lot of House (selfStart): GMS 272.3 packet captures (2026-11-21, recordings 04 and 05). Away
# from the Construction Site while the house is being built it says to wait; elsewhere outside your Home it says to go
# back; in your new house it plays your thoughts and hands the quest in straight away (GMS sends no start for it).
from net.swordie.ms.client.character.home import Home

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

if sm.getFieldID() != Home.HOME_FIELD and sm.getFieldID() != Home.CONSTRUCTION_SITE and Home.isRebuilding(chr):
    # away from the site while it's being built (recording-05, in the square)
    me("#bIt seems like construction will be completed soon. Let's wait a little longer.")
elif sm.getFieldID() != Home.HOME_FIELD:
    me("#bConstruction seems to have been completed. Let's go back to home.\r\n(* This quest can only be done within "
       "the Home system.)")
else:
    me("#bThis really is my house... ")
    me("#bWill I be able to fill this empty space on my own in the future? ")
    me("#bIt's so cooooooool! ")
    me("#bBut... Where do I start?")
    me("#bSo far, it's been easy to do with Alvin and Amy helping me out... ")
    me("#bWill they stick around in the future, I wonder? ")
    me("#bI should ask Alvin and Amy to be the caretakers of my home!")
    sm.completeQuestNoRewards(parentID)
    sm.showQuestCompleteEffect()
sm.dispose()
