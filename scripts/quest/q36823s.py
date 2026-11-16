# 36823 [Ren] Beyond the Mountain - start
REN = 3006670
SOMEWHERE_IN_THE_TRAVELERS_GUILD_993267321 = 993267321

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendNext("#face0##fc0xFFbfbfbf#(I should have known that ordinary herbs wouldn't be enough. And we won't even have them, once the snows fall.)")
sm.sendSay("#face2##fc0xFFbfbfbf#(And... I won't worry Saya by saying so, but I don't think I have enough inner strength to keep her going for much longer.)")
if not sm.sendAskYesNo("#face0##fc0xFFbfbfbf#(I should head to town and see if Karman has any news. The elixir we talked about won't be easy to find...but if anyone can manage it, the guild master of the Traveler's Guild can.)\r\n#b(* If you accept, you will move to the Traveler's Guild.)"):
    sm.dispose()
sm.warp(SOMEWHERE_IN_THE_TRAVELERS_GUILD_993267321)
sm.dispose()
