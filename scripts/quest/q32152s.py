npc = 1401004
RECOMMENDATION_LETTER = 4032375  # taken by the hand-in at Fanzy

sm.setSpeakerID(npc)
if sm.sendAskAccept("#h0#, could you spare me a moment? I received a request for help, and I can't think of anyone better than you."):
    sm.sendNext("There has been an incident at the #bEllinel Fairy Academy#k. A human magician has trespassed in the sacred halls of the fairy school.")
    if sm.sendAskYesNo("Fanzy will take you into the land of the fairies. I can send you to him directly, if you'd like."):
        if sm.canHold(RECOMMENDATION_LETTER):
            sm.giveItem(RECOMMENDATION_LETTER)
            sm.startQuest(parentID)
            sm.warp(101030000)
        else:
            sm.sendNext("Please have 1 or more free spaces in your ETC Inventory.")
