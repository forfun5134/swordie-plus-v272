# 68554 [Sengoku Warriors] Victoria or Bust - end
KANNA = 9131016
ATHENA = 9131012
PARAM = 36

def say(speaker, text, first=False):
    sm.setSpeakerType(3)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(speaker)
    sm.setParam(PARAM)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)

say(ATHENA, "#face0#You... I've never seen you before. Who are you?", True)
say(KANNA, "#face0#(Athena Pierce waits patiently as you explain everything that's happened since Honnou-ji temple.)")
say(ATHENA, "#face0#A #bdimension shift#k... That's a difficult story to believe.")
say(ATHENA, "#face1#Ah, don't be mistaken. I don't think you're lying.")
say(ATHENA, "#face1#There was a strange light observed in Zipangu a few months ago. It matches your story.")
say(ATHENA, "#face0#It's just...unexpected.")
say(KANNA, "#face0#Thank you for understanding.")
say(ATHENA, "#face0#This is troubling news... As much as I'd love to help you, I'm afraid this is beyond my area of expertise.")
sm.completeQuest(parentID)
sm.dispose()
