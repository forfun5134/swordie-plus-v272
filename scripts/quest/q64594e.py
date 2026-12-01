# 64594 [Home] A Nice Place to Sit (end, Alvin): after the Fabric Armchair is placed (Home.tutorialStep
# "armchair"). Quest.wz has no requirement, but in GMS the placing quests (64599 table and clock, tested by Sena) don't
# hand in until the furniture is placed. Alvin then invites you to the square: [Home] A Tour of Town Square (64595).
# Lines from GMS footage (2026-11-20, 2026-11-21: the reminder when the armchair isn't placed, and "I'm a little
# busy...", which doesn't start the tour).
TOUR = 64595
HOME_QR = 89999941  # server-only record (GameConstants.HOME_QR): furniture steps (Home.tutorialStep)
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

if sm.getQRValue(HOME_QR, "armchair") != "1":
    alvin("First, open your inventory and double-click the Fabric Armchair to move it to #b[furnishing storage]#k.")
else:
    alvin("Ha, I knew it... I've got an eye for these things!")
    alvin("I created a minimalist interior design that maximizes simple beauty by arranging a fabric sofa with a simple "
          "gray-toned wooden bed! What do you think? Doesn't your home look super neat now?")
    me("It definitely looks more like a home now than before. Thank you, Alvin!")
    alvin("So... You're going to live here from now on, right?")
    me("I guess?")
    alvin("Nice! I was a little lonely because the house next door was always empty. I'm so happy that a cool person "
          "like you moved in, #h0#.")
    sm.completeQuest(parentID)
    answer = alvin("If you have time, would you like to go to the square with me? I'll introduce you to our other "
                   "neighbors!\r\n#b#L0#Yep!#l\r\n#L1#I'm a little busy...#l#k")
    if answer == 0:
        sm.startQuestNoCheck(TOUR)
        alvin("Great! It's right over there to the left.")
    else:
        alvin("Ah, that's too bad. When do you think you'll be available?")
sm.dispose()
