# 58730 [Mushroom Shrine Tales] Daidarabotchi's Second Message - start
BOX = 37
KINO_KONOKO = 9110002
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
MUSHROOM_FOREST = 800000100

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendNext("#face0##b#h0##k! After you brought me the Fire Element, Daidarabotchi sent me another vision!")
sm.sendSay("#face0#According to my vision, the Oni deep in The Spiritwilds have the Metal element. Please bring it to me.")
sm.setParam(BOX_FLIP)
sm.sendSay("What are the Oni?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendSay("#face0#Oni are a brutal and savage race of Yokai. In my vision, Daidarabotchi said that they have gone berserk and are scattering the lifeforce of the sacred tree Kamuna.  ")
sm.sendSay("#face0#Find the Sacred Idols destroyed by the Oni. You can use them to restore the lifeforce stolen from Kamuna. ")
sm.setParam(BOX_FLIP)
sm.sendSay("I'm not sure exactly how that works, but if it will help Takeno, I'll do it. ")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendSay("#face0# A-and...  ")
sm.setParam(BOX_FLIP)
sm.sendSay("Was there something else?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendSay("#face2#...Thanks.")
sm.setParam(BOX_FLIP_CLOSEABLE)
selection = sm.sendNext("(She seems to be expecting me to say something.)\r\n\r\n#L0# 'I don't need your thanks. I'm just doing this to help Takeno.'#l\r\n#L1# 'Your sister's going to be okay. Don't worry.'#l")
if selection != 0:
    sm.dispose()
sm.setParam(BOX_FLIP)
sm.sendNext("I don't need your thanks. I'm just doing this to help Takeno.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendSay("#face1#...Right. Just be careful out there, okay?")
sm.startQuest(parentID)
sm.setQuestEx(parentID, "state", "0")
sm.warp(MUSHROOM_FOREST)
sm.dispose()
