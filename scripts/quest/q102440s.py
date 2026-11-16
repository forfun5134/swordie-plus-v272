# [Hyper Blink] Look Good, Feel Good!
SPIEGELMANN = 9063175
BOX = 37
BOX_WIDE = 45
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
GUIDE_UI = 1561
MISSION_UI = 1562
BEAUTY_VIDEO = "https://g.nexonstatic.com/maplestory/cms/v1/ms-hyper-blink-beauty-igv"

sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
answer = sm.sendAskYesNo("#face0#Before we begin, do you want to see the mission guide I prepared for you?\r\nIf you select #b#eNo#k#n, you'll proceed with the mission right away!")
sm.startQuest(parentID)
if answer:
    sm.playWebVideoAndWait(BEAUTY_VIDEO)
sm.setQuestEx(parentID, "step", "1" if answer else "skip")
if answer:
    sm.closeUI(GUIDE_UI)
    sm.closeUI(MISSION_UI)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#Fashion is a key point of culture here in Maple World--if you couldn't tell from my dashing getup.")
sm.setParam(BOX_FLIP)
sm.sendSay("How do I make myself look better?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Decoration items! They apply over your equip, so you can keep all your stats but still look fabulous.")
sm.setParam(BOX_WIDE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Open the Decoration window (O) to see what you have equipped, or check the Decorations button in your Equipment window (E).")
sm.setParam(BOX_WIDE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#You can save new looks in your Beauty Salon, allowing you to switch styles on the fly.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Saving a look is as simple as selecting a slot and clicking the Save button.\r\nThis can be done for both hair and face styles.")
sm.hyperBlinkMeet(parentID, "mannequin")
sm.dispose()
