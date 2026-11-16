# Henesys (874010029) - Touch of Chaos scene after the fight
BOX = 37
KANNA = 9131016
FRANCIS = 9130067
HENESYS_BOWMAN_SCHOOL = 100000201
ZOOM_SCALE = 1500
ZOOM_X = 90
ZOOM_Y = 260
FADE_MS = 500

def say(speaker, text, first=False):
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(speaker)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)

sm.lockInGameUI(True, False)
sm.zoomCamera(0, ZOOM_SCALE, 0, ZOOM_X, ZOOM_Y)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.setSpeakerType(3)
sm.setColor(1)
say(FRANCIS, "#face8#Who are you? Get out of my house! I'm not buying anything!", True)
sm.sendDelay(600)
say(KANNA, "#face1#You're the one who attacked me.", True)
say(FRANCIS, "#face8#Another day, another cheeky intruder.")
say(FRANCIS, "#face8#Can't a guy work in peace?")
say(KANNA, "#face0#...")
sm.sendDelay(300)
say(FRANCIS, "#face8#And why're they always beating me up...? *sob*...", True)
say(FRANCIS, "#face8#What about a man's right to privacy? Is this what my life's come to...?")
say(KANNA, "#face0#If you would just calm yourself... I have come to ask you questions that will affect the fate of this world.")
say(FRANCIS, "#face8#Ask your questions then and get out of here.")
say(FRANCIS, "#face8#Unless you want to beat me up some more!")
say(KANNA, "#face0#...")
sm.sendDelay(300)
say(KANNA, "#face0#I was told a beautiful man, dressed similarly to myself, was here.", True)
say(KANNA, "#face0#Tell me what you know of him.")
say(FRANCIS, "#face6#I knew you were here because of that #rpretty boy#k.")
say(FRANCIS, "#face6#He asked to join the Black Wings.")
say(FRANCIS, "#face6#Told me we should team up. That he had a whole army on his side.")
sm.sendDelay(300)
say(KANNA, "#face1#Did you...accept his offer?", True)
say(FRANCIS, "#face6#No, I don't make the decisions around here.")
say(FRANCIS, "#face6#And nobody talks to the #rboss#k. Nobody.")
sm.sendDelay(300)
say(KANNA, "#face1#Did the beautiful man tell you his name?", True)
say(FRANCIS, "#face6#Ake...")
say(FRANCIS, "#face6#Akechyou Mister Heyday. That was it.")
say(KANNA, "#face1##rAkechi Mitsuhide#k!")
say(FRANCIS, "#face6#Well, whatever his name was, I just passed the message on to the boss and went back to my work.")
say(FRANCIS, "#face6#Which is exactly what I should be doing now. Now get out of here!")
say(KANNA, "#face1#Wait, I need to talk to your master!")
say(FRANCIS, "#face6#NO MEANS NO, YOU WEIRDO.")
say(KANNA, "#face0#...")
sm.sendDelay(300)
say(FRANCIS, "#face8#GET OUT OF HERE!", True)
say(KANNA, "#face0#...I should go back and report to #bAthena Piece#k and the #rPrincess#k.")
sm.sendDelay(1000)
sm.blind(True, 255, 0, 0, 0, FADE_MS)
sm.sendDelay(FADE_MS)
sm.moveCameraBack(0)
sm.lockInGameUI(False, True)
sm.warp(HENESYS_BOWMAN_SCHOOL)
sm.dispose()
