# Zipangu : Unfamiliar Hillside (874010018) - Kanna story scene
BOX = 37
YAMANAKA_YUKIMORI = 9401186
KANNA = 9131016
KANNA_POWERLESS = 68533
BOX_CLOSEABLE = 36
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KANNA)
sm.sendNext("#face0#My strength has returned a little...")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(YAMANAKA_YUKIMORI)
sm.sendNext("#face1#Wow! Your recovery is speeding along!")
sm.sendSay("#face1#Why don't you take a breath and meditate on your returning skills?\r\n\r\n#r(Press the default hotkey (K) to assign SP. Assign any frequently used skills to your skill bar.)")
sm.startQuestNoCheck(KANNA_POWERLESS)
sm.avatarOriented("UI/tutorial.img/kanna/skill")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(YAMANAKA_YUKIMORI)
sm.sendNext("#face0#please grant me courage.")
sm.dispose()
