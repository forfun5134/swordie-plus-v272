# Advanced Knighthood trial (36510): Eckhart sends the Knight to the Third Drill Hall to face the inner darkness
execfile("scripts/quest/_dialogue.py")

ECKHART = 1541137
DRILL_HALL_ENTRANCE = 130020000

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ECKHART)
sm.sendNext("#face0#You want to take the #bAdvanced Knighthood#k Trial? ...Well, I know you've been practicing a lot, and the other knights do look up to you.")
sm.sendSay("#face0#Now, I can say that you're qualified.")
sm.sendSay("#face0#Okay, well, if you want to take the exam, then as Chief Knight of Darkness, I'll sign off on it for you. Just be aware, you can't muscle your way through this one. It's a test of #bspirit#k.")
sm.sendSay("#face0#You look like you don't understand what I'm saying. To prove your faith, you need to face your #binner darkness#k.")
if sm.sendAskAccept2("#face0#Go to the #bThird Drill Hall#k face your inner self, and if you don't die, you pass.\r\n\r\n#b(* If you accept, you will be moved to the Entrance to the Drill Hall.)"):
    sm.startQuest(parentID)
    sm.warp(DRILL_HALL_ENTRANCE)
sm.dispose()
