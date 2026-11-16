# Barbara's Fishing Kit (2431796) | used on the skiff during How About a Fish-Witch? (32179)
HELMSMAN_TANYA = 1510006
NORA = 1510007
MIDDLE_OF_THE_STRAIT = 141060000
SMALL_FISH = 4030027
BIG_FISH = 4030028
BIG_FISH_LIMIT = 5
CATCHES = 3
CAUGHT_BIG = 0
CAUGHT_SMALL = 1
NOTHING_BITES = 2
SPEAKER_PARAM = 5
SMALL_FISH_LINES = [
    "I'd choke to death on the bones if I tried to eat this. I'd better let it go.",
    "It was nice to meet you, tiny fish! Sorry I put a hook in your mouth!",
]
THOUGHT_PARAM = 17
LOOK_PARAM = 16

if sm.getFieldID() != MIDDLE_OF_THE_STRAIT:
    sm.setSpeakerID(NORA)
    sm.sendSayOkay("#b(Barbara said there was a great place to fish, just north of her house.)")
    sm.dispose()

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(HELMSMAN_TANYA)
if sm.hasItem(BIG_FISH, BIG_FISH_LIMIT):
    sm.sendSayOkay("Matey, this boat's gonna sink if we haul any more fish on board. Let's get back to #bFrostwitch Barbara#k.")
    sm.dispose()

sm.setParam(SPEAKER_PARAM)
sm.sendNext("...")
sm.setInnerOverrideSpeakerTemplateID(NORA)
sm.sendSay("*Bzzzt*")
sm.setParam(THOUGHT_PARAM)
sm.setInnerOverrideSpeakerTemplateID(0)
sm.sendSay("#bHmm? I'm receiving some kind of signal.")
catch = sm.getRandomIntBelow(CATCHES)
if catch == CAUGHT_BIG:
    sm.giveItem(BIG_FISH)
    sm.showFieldEffect("Yut/goal")
    sm.setParam(SPEAKER_PARAM)
    sm.setInnerOverrideSpeakerTemplateID(HELMSMAN_TANYA)
    sm.sendSay("#i4030028##b#t4030028#\r\n\r\nHold on to your tailbone, matey! We got us a big one!")
    sm.setInnerOverrideSpeakerTemplateID(NORA)
    sm.sendSay("Great! This should be plenty of food for us!")
elif catch == CAUGHT_SMALL:
    sm.chat("You released the little fishy.")
    sm.setParam(LOOK_PARAM)
    sm.sendSay("#i4030027##b#t4030027#\r\n\r\n#k" + SMALL_FISH_LINES[sm.getRandomIntBelow(len(SMALL_FISH_LINES))])
else:
    sm.chat("The fish outsmarted you this time.")
    sm.setParam(LOOK_PARAM)
    sm.sendSay("Nothing... Try, try again.")
sm.dispose()
