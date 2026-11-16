# 36837 [Ren] New Shores - start
FAROL = 3006665
SOMEWHERE_ON_THE_SEASHORE = 410004112

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(FAROL)
sm.sendNext("#face0#You're from Karman, yeah? He told me to expect you.")
sm.sendSay("#face0#Time for a crash course in portal travel! Heh, you should have seen the rigamarole we went through when it first opened up--they didn't even let us eat a proper breakfast, in case it made us sick. The guild master must have a lot of faith in you, if he's letting you through to Maple World without any real prep.")
if not sm.sendAskYesNo("#face0#Ready to head over to the Interdimensional Portal now?\r\n\r\n#b(* If you accept, you'll move to Somewhere on the Seashore.)"):
    sm.dispose()
sm.startQuest(parentID)
sm.warp(SOMEWHERE_ON_THE_SEASHORE)
sm.dispose()
