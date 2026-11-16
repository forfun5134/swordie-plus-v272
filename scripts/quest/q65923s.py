# 65923 The First Form - the Junior Disciple, Xuanshan School
execfile("scripts/quest/_moxuan_story.py")

line(JUNIOR_DISCIPLE, "#face0#Brother, I'm punching hard, but it doesn't feel like I'm hitting hard.", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#It's a matter of shifting your weight as you punch. Check your stance and firmly plant your feet.", param=BOX_CLOSEABLE)
sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(JUNIOR_DISCIPLE)
if sm.sendAskAccept2("Can you give us a demonstration?"):
    line(MO_XUAN, "#face2#Haha. All right. Pay attention.", True, param=BOX_CLOSEABLE)
    sm.sendSay("#face1#(I should set a good example for the others.)")
    sm.sendSay("#face1#(Maybe it's time to demonstrate the Xuanshan Form for them.)")
    sm.sendSay("#face1#(I can assign Xuanshan Arts to a hotkey by opening the Skill window.)")
    line(MO_XUAN, "#face1#(Press the K key to open the Skill window.)")
    sm.startQuest(parentID)
    sm.systemMessage("Press the K key to open the Skill window.")
    sm.systemMessage("Each time you level up, you obtain SP used to enhance your skills.")
    sm.systemMessage("Assigns to the Hotkey slots in the bottom right to use them quickly.")
sm.dispose()
