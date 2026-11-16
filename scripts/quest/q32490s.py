# 32490 [Kritias] Sudden Kingdom - start
NEINHEART = 1101002
FREEZING_FOREST_2 = 241000218

sm.setSpeakerType(4)
sm.setSpeakerID(NEINHEART)
sm.sendNext("#h0#, did you hear about a #bkingdom that appeared suddenly#k near Leafre? From what I heard, there's a castle floating upside down in that kingdom's sky. Floating castle in the sky? Never heard of it.")
sm.sendSay("I'm concerned that it might have to do with Black Mage since it has appeared in times like this.")
if sm.sendAskAccept2("Would you investigate this strange kingdom?\r\n\r\n#b#e(* Accept to move to the relevant map.)#n#k"):
    sm.startQuest(parentID)
    sm.warp(FREEZING_FOREST_2)
sm.dispose()
