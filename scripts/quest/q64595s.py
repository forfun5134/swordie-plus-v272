# 64595 [Home] A Tour of Town Square (start, Alvin). Lines from GMS footage (2026-11-20, "I'm a little busy..."
# 2026-11-21). The tour itself plays when you go to the square (portal/myHomeExit ->
# field/enter_871000012).
ALVIN = 9400921
AMY = 9400920

def alvin(text):
    sm.resetParam()  # box-chat flags persist between lines; start each line clean
    sm.setSpeakerID(ALVIN)
    sm.setBoxChat()
    return sm.sendNext("#face0#" + text)

def amy(text):
    sm.resetParam()  # box-chat flags persist between lines; start each line clean
    sm.setSpeakerID(AMY)
    sm.setBoxChat()
    return sm.sendNext("#face0#" + text)

def me(text):
    sm.resetParam()  # box-chat flags persist between lines; start each line clean
    sm.setBoxChat()
    sm.flipBoxChat()
    sm.flipBoxChatPlayerAsSpeaker()
    return sm.sendNext(text)

answer = alvin("If you have time, would you like to go to the square with me? I'll introduce you to our other "
               "neighbors!\r\n#b#L0#Sure!#l\r\n#L1#I'm a little busy...#l#k")
if answer == 0:
    sm.startQuest(parentID)
    alvin("Great! It's right over there to the left.")
else:
    alvin("Ah, that's too bad. When do you think you'll be available?")
sm.dispose()
