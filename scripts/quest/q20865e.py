# 20865 The Path of a Thunder Breaker - end (Hawkeye, Ereve): the 1st job advancement to Thunder Breaker
NPC = 1101007
JOB = 1500
ITEM1 = 1482000
IMPERIAL_RECALL = 10001245

sm.setSpeakerID(NPC)
if sm.sendAskAccept2("#face0#All formality aside, are you SURE you want to become a Thunder Breaker? There's no changing your mind later."):
    if not (sm.canHold(ITEM1)):
        sm.sendSayOkay("Please make more room in your inventory.")
        sm.dispose()
    sm.giveItem(ITEM1)
    sm.completeQuest(parentID)
    sm.jobAdvance(JOB)
    sm.setSTR(4)
    sm.setINT(4)
    sm.setDEX(4)
    sm.setLUK(4)
    sm.setAP(4 + chr.getLevel() * 5)
    if not sm.hasSkill(IMPERIAL_RECALL):
        sm.giveSkill(IMPERIAL_RECALL)
    sm.sendNext("#face0#Excellent, you are now a Thunder Breaker. As you grow more powerful, remember to assign your stats in the Stats window (S). If you can't decide how, you can always use #bAuto-Assign#k.")
    sm.sendSay("#face0#I've increased your Equip, Use, Etc, and Set-up inventory, so you can hold more knightly goodies.")
    sm.sendSay("#face0#I've also given you some #bSP#k. Open your #bSkill menu#k to learn some new skills. You won't be able to learn everything right away, of course. And some skills require that you master other skills first...")
    sm.sendSay("#face0#Now that you are a knight. I would have you undertake an official mission.\r\n\r\n#r(* If you don't perform the Victoria Island Dispatch, you may have difficulty understanding the story later.)")
    sm.sendSay("#face0#Now, get out there and make Cygnus proud!")
sm.dispose()
