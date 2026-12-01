# 64592 [Home] A Sunny Space (end, Alvin): after the bed is moved (Home.tutorialStep "bed"). Quest.wz has no
# requirement, but GMS doesn't hand it in until the bed is moved (seen 2026-11-21). The reminder, its picture, the
# lines and faces are from a GMS packet capture (2026-11-21). Then Alvin has you try the bed: starts [Home] A
# Moment's Rest (64593).
ALVIN = 9400921
MOMENTS_REST = 64593
HOME_QR = 89999941  # server-only record (GameConstants.HOME_QR): furniture steps (Home.tutorialStep)
TIP = "Effect/DirectionWz2.img/effect/myHomeTuto/2"

# Dialogue exactly as GMS sends it (packet capture 2026-11-21): NPC lines are box chat with param 0x25 (not
# cancellable, override speaker, box chat) and the portrait NPC as the inner speaker; the player's lines are param
# 0x39 (not cancellable, flipped, player as speaker, box chat). The texts carry GMS's own #face# and #b codes.
def npc_line(portrait, text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x25)
    sm.setInnerOverrideSpeakerTemplateID(portrait)
    return sm.sendNext(text)

def me(text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x39)
    return sm.sendNext(text)


def alvin(text):
    return npc_line(ALVIN, text)

if sm.getQRValue(HOME_QR, "bed") != "1":
    alvin("#face1#You haven't moved anything yet! I get it, moving into a new place is overwhelming. So, how about we "
          "run through it again? ")
    sm.onLayer(900, "0", 0, -80, 12, TIP, 4, False, -1, False)
    alvin("#face1#First of all, you can switch for moving furnishings by pressing #i3801392##t3801392# in the Home "
          "menu.")
    alvin("#face1#After that, you just need to click the bed and click the location where you want to move it.")
    sm.offLayer(300, "0", False)
    alvin("#face2#Would you like to try it again?")
else:
    alvin("#face0#I knew it! You've only moved the bed, but the house already seems bigger and more cozy!")
    alvin("#face1#Why don't you try lying in bed? ")
    alvin("#face2#You can lie down if you click the bed after getting close to it. Forget that I'm here, and tuck "
          "yourself in! ")
    sm.completeQuest(parentID)
    sm.startQuestNoCheck(MOMENTS_REST)
sm.dispose()
