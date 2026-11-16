# 20520 Knight's Dignity - start
SHINSOO = 1101001
NEINHEART = 1101002
MOUNTS_FOR_KNIGHTS = 20521

sm.setSpeakerType(4)
sm.setSpeakerID(SHINSOO)
sm.sendSayOkay("To become stronger, for Maple World...")
sm.setSpeakerID(NEINHEART)
sm.sendNext("Wow, you have already reached Level 50, yet why are you still walking around like that? I mean, you've reached Level 50, but you are still walking around with your own feet. That's an unusual behavior for a Knight like you.")
if sm.sendAskAccept2("Well, I suppose it's up to you, but by doing that, you also risk marring the pride and honor of the Empress. This is why I am here to give you a helpful pointer. It's called #bMonster Riding#k. Of course you're interested in this, right?"):
    sm.startQuest(parentID)
    sm.completeQuest(parentID)
    sm.sendSayOkay("There's a special mount that only the Cygnus Knights can enjoy. If you are interested, visit #bEreve#k. I will give you more information on it.")
    sm.startQuest(MOUNTS_FOR_KNIGHTS)
sm.dispose()
