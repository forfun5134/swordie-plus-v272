# A Divine Power: Edea sends the character to Carlisle in the Palace Main Hall, where the quest ends
PALACE_MAIN_HALL = 993141029
EDEA = 3004431

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.sendNext("#h0#, do you have a moment? I have an update on the #bmagic barrier#k we discussed earlier. ")
sm.sendSay("During the battle, I was able to take a closer look at this barrier, and made some progress towards mitigating its effects.")
sm.sendSay("Between Carlisle's information and my own research, we've concluded that this barrier was made with a #rTranscendent's#k power.")
if sm.sendAskAccept2("Carlisle can fill you in on the details. I believe he's waiting for you now.\r\n\r\n#b(* f you accept, you will be moved.)#k "):
    sm.startQuest(parentID)
    sm.warp(PALACE_MAIN_HALL, 0)
sm.dispose()
