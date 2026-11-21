# "Claim Creation Reward" (quest 103061) completion: the client can send the complete request when the alert is
# already in progress. Give the creation gift here too, then close the quest.
from net.swordie.ms.client.character.challenger import ChallengerWorld

if ChallengerWorld.claimCreationGift(chr):
    sm.sendSay("You have received the Challenger World Character Creation Gifts.\r\nPlease check your inventory.")
else:
    sm.sendSay("This character has already received the Challenger World Character Creation Gifts.\r\n"
               "Please check your inventory.\r\n"
               "#r* Available Gift Count: %d#k" % ChallengerWorld.remainingCreationGifts(chr))
if sm.hasQuest(103061):
    sm.completeQuest(103061)
