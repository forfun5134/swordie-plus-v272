# 58721 [Mushroom Shrine Tales] Kino Konoko's Request - start
KINO_KONOKO = 9110002
BOX_CLOSEABLE = 36
BOX_FLIP_CLOSEABLE = 56
BOX = 37
ENTRANCE_TO_THE_SPIRITWILDS = 800010000

sm.setSpeakerType(4)
sm.setSpeakerID(KINO_KONOKO)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendNext("#face0#Thank you for coming to help me.")
sm.sendSay("#face0#I'll get right to the point... I have a younger sister who is sick.")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("Huh? You have a younger sister?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendSay("#face0#Yes. Her health has always been poor, so she mostly keeps to the inside of the shrine. But... lately her health has worsened, and just making it through the day has become a struggle.")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("That's terrible... Can't you take her to a doctor?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendSay("#face0#I'm afraid there's no medicine that can help her... She has a disease of the blood. All I can do is pray to the great #bDaidarabotchi#k for aid...")
sm.sendSay("#face0#My prayers went unanswered for so long... but a a few days ago, she finally spoke to me! She said my sister will become healthy again if I gather the Five Elements.")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("The Five Elements?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendSay("#face0#Yes, the Five Elements are pieces of the spirit of Zipangu. There are five in total, and each one is watched over by a guardian...")
sm.sendSay("#face0#Daidarabotchi said that I should start with the Fire element, which is in the care of the Raccoon Yokai. They are one of many kinds of magical beings living in Zipangu")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
if not sm.sendAskYesNo("#face0#Please... will you help me collect the Five Elements for my sister?"):
    sm.dispose()
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendNext("#face0#You will? Thank you so much!")
sm.sendSay("#face0#The Raccoon Yokai live on Raccoon Hill in The Spiritwilds.\r\nI leave it to you.")
sm.completeQuestNoCheck(parentID)
sm.warp(ENTRANCE_TO_THE_SPIRITWILDS)
sm.dispose()
