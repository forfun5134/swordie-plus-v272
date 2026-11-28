# "Claim Creation Reward" (quest 103061): GMS gives the Challenger World creation gift when the player clicks it,
# not at login.
from net.swordie.ms.client.character.challenger import ChallengerWorld

if ChallengerWorld.claimCreationGift(chr):
    sm.sendSay("You have received the Challenger World Character Creation Gifts.\r\nPlease check your inventory.")
else:
    sm.sendSay("This character has already received the Challenger World Character Creation Gifts.\r\n"
               "Please check your inventory.\r\n"
               "#r* Available Gift Count: %d#k" % ChallengerWorld.remainingCreationGifts(chr))
    ChallengerWorld.completeCreationGiftQuest(chr)
# a start script runs before the quest is in progress, so start it here or the complete below does nothing
if not sm.hasQuestCompleted(103061):
    if not sm.hasQuest(103061):
        sm.startQuestNoCheck(103061)
    sm.completeQuest(103061)
