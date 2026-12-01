# 64594 [Home] A Nice Place to Sit (start, Alvin): Alvin's housewarming gift, the Fabric Armchair (2672015).
# Lines from GMS footage (2026-11-20).
from net.swordie.ms.client.character.home import Home
ARMCHAIR = Home.FABRIC_ARMCHAIR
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

if not sm.canHold(ARMCHAIR):
    sm.chat("Make room in your Use inventory first.")
else:
    alvin("[#i%d# #t%d#]\r\nHere, I brought a housewarming gift. It's a soft armchair where you can sit and relax, "
          "probably more comfortably than on a broken wooden chair." % (ARMCHAIR, ARMCHAIR))
    alvin("If you open your inventory and double-click the #t%d#, you can move it to #b[Furnishing Storage]#k."
          % ARMCHAIR)
    alvin("After that, you can check out the armchair by pressing the #i3801391# #b[Furnishing Storage]#k button in "
          "the Home menu, and press the [Place] button to place it wherever you want. Just note that you can't place "
          "it on top of a bed that has already been placed. Want to try setting it out somewhere?")
    sm.startQuest(parentID)
    if sm.hasQuest(parentID):
        sm.giveItem(ARMCHAIR)
        Home.refreshMenu(chr)  # Furnishing Storage opens on the Home bar now (GMS footage)
        alvin("I hope you like it, #h0#!")
sm.dispose()
