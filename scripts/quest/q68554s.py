# 68554 [Sengoku Warriors] Victoria or Bust - start
KANNA = 9131016
KINO = 9110002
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

say(KANNA, "#face0#One more thing. I'd like to learn more about this world and find allies. Do you have any ideas where I might go to do that?", True)
say(KINO, "#face0#This is just a shrine, so there's not much I can do to help you there.")
say(KINO, "#face0#If you can get a meeting with #bEmpress Cygnus of Ereve#k, that would be your best bet. Or you could try the #bExplorers#k on Victoria Island.")
say(KINO, "#face0#You might've guessed from their name, but they tend to explore all over Maple World.")
say(KINO, "#face0##bAthena Pierce#k is basically their boss. I'd start with her.")
say(KANNA, "#face0#Thank you. You've been very helpful.")
sm.startQuestNoCheck(parentID)
sm.dispose()
