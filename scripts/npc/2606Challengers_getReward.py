# Challenger World (Event List 1/0, window 1799, button 1801): the character creation perk claim.
# GMS 2026-11-22 21:33, Maple Administrator: three pages, then YES/NO. The text below is GMS's own, captured
# byte for byte; the claim is once per character and at most 5 per account, and deleting a character does not
# roll the count back.
from net.swordie.ms.client.character.challenger import ChallengerWorld

if ChallengerWorld.creationGiftClaimed(chr):
    sm.sendSayOkay("This character has already received the Challenger World Character Creation Gifts.\r\n"
                   "Please check your inventory.\r\n"
                   "#r* Available Gift Count: %d#k" % ChallengerWorld.remainingCreationGifts(chr))
    ChallengerWorld.completeCreationGiftQuest(chr)
else:
    sm.sendNext("Welcome to the #bChallenger World#k!\r\n"
                "Get your #bChallenger World Character Creation Perks#k!\r\n\r\n"
                "Your #bEquip, Use, Etc, and Set-up tabs will be expanded to 64 slots#k, and you will get a "
                "#bChallenger World Character Creation Gifts#k as well.\r\n\r\n"
                "#r* The perks can be received up to a total of 5 times in Challenger Worlds, and deleting a "
                "character will not roll the count back. Please make sure to claim the reward only with the "
                "characters you most want to have it.#k")
    sm.sendNext(ChallengerWorld.creationSlotSummary(chr))
    if sm.sendAskYesNo("Would you like to receive the #bslot expansion perks and the Challenger World Character "
                       "Creation Gifts#k now?\r\n\r\n"
                       "#fUI/UIWindow2.img/Quest/quest_info/summary_icon/reward#\r\n\r\n"
                       "#b#i2435851:# #t2435851:#(7 Days) x1#k\r\n"
                       "#b#i2000019:# #t2000019:#(Permanent) x1,000#k\r\n"
                       "#b#i4000999:# #t4000999:#(Permanent) x1,000#k"):
        if ChallengerWorld.claimCreationGift(chr):
            sm.sendSayOkay("Here are your #b#bEquip,#k #bUse,#k #bEtc,#k #bSet-up Slot Explansion Perks and "
                           "Challenger World Character Creation Gifts#k.\r\n\r\n"
                           "#fUI/UIWindow2.img/QuestIcon/4/0#\r\n"
                           "#b#i2435851:# #t2435851:#(7 Days) x1#k\r\n"
                           "#b#i2000019:# #t2000019:#(Permanent) x1,000#k\r\n"
                           "#b#i4000999:# #t4000999:#(Permanent) x1,000#k")
        else:
            sm.sendSayOkay("This character has already received the Challenger World Character Creation Gifts.\r\n"
                           "Please check your inventory.\r\n"
                           "#r* Available Gift Count: %d#k" % ChallengerWorld.remainingCreationGifts(chr))
            ChallengerWorld.completeCreationGiftQuest(chr)
    else:
        sm.dispose()
