# Claim Your Tera Burning Gift! (Event List): the gift once per Tera Burning character
from net.swordie.ms.client.character.challenger import ChallengerWorld
from net.swordie.ms.client.character.challenger.ChallengerWorld import TeraGiftClaim

MAPLE_ADMINISTRATOR = 9010000
PARAM = 4

def gift_list():
    text = ""
    for item in ChallengerWorld.teraGiftItemIds(chr):
        text += "\r\n#i%d# #b#t%d##k" % (item, item)
    return text

sm.setSpeakerID(MAPLE_ADMINISTRATOR)
sm.setParam(PARAM)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if not ChallengerWorld.isTeraBurning(chr):
    sm.sendSayOkay("Only #bTera Burning#k characters can claim this gift.")
elif ChallengerWorld.isTeraGiftClaimed(chr):
    sm.sendSayOkay("You've already claimed your #bTera Burning#k gift.")
elif sm.sendAskYesNo("Would you like to claim your #bTera Burning#k gift?\r\n" + gift_list()):
    result = ChallengerWorld.claimTeraGift(chr)
    if result == TeraGiftClaim.GIVEN:
        sm.showQuestItemsEffect(ChallengerWorld.teraGiftItemIds(chr))
        sm.sendSayOkay("Here's your #bTera Burning#k gift. Good luck on your journey!")
    elif result == TeraGiftClaim.NO_ROOM:
        sm.sendSayOkay("Please make room in your inventory first. You need space for:\r\n" + gift_list())
    elif result == TeraGiftClaim.CLAIMED:
        sm.sendSayOkay("You've already claimed your #bTera Burning#k gift.")
    else:
        sm.sendSayOkay("The gift couldn't be given right now. Please try again later.")
