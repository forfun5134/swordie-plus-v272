# Challenger World (Event List 1/0, window 1799): the character creation gift claim.
# GMS answers a repeat claim with "This character has already received the Challenger World Character Creation Gifts.
# Please check your inventory. * Available Gift Count: 4".
from net.swordie.ms.client.character.challenger import ChallengerWorld

if ChallengerWorld.claimCreationGift(chr):
    sm.sendSay("You have received the Challenger World Character Creation Gifts.\r\nPlease check your inventory.")
else:
    sm.sendSay("This character has already received the Challenger World Character Creation Gifts.\r\n"
               "Please check your inventory.\r\n"
               "#r* Available Gift Count: %d#k" % ChallengerWorld.remainingCreationGifts(chr))
    ChallengerWorld.completeCreationGiftQuest(chr)
