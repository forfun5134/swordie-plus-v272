# [Silent Crusade] Coiled Skin - start
from net.swordie.ms.ext import ServerHooks

execfile("scripts/quest/_silent_crusade.py")

LEAFRE = 240000000
HOBLINS_HIDEOUT = 993217347

boxSay(CROW, "You're that rookie. Hmph, you look weaker than I expected. Anyway, you know what you're here to do, right? We're going to have to take down the master monsters. They're more ferocious than usual, so you better stay focused.")
boxYou("#bYou don't have to tell me that. I already know. #k ")
boxSay(CROW, "Hmph, are you talking back to me? How rude. Go to the #bHoblin's Hideout#k and defeat the #bMaster Hoblin#k. Me? I don't work with anyone, especially a rookie who doesn't know anything. ")
if boxAsk(CROW, "So, can you defeat the monsters by yourself? "):
    boxSay(CROW, "All right. Don't get hurt because I don't wanna get in trouble.")
    if ServerHooks.isAutomated(chr):
        if not sm.hasQuest(parentID):
            sm.startQuest(parentID)
        sm.completeQuest(parentID)
        sm.warp(LEAFRE)
        sm.dispose()
    sm.warpInstanceIn(HOBLINS_HIDEOUT, 0)
sm.dispose()
