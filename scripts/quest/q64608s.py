# 64608 [Home] Alvin the Caretaker (start, Alvin): GMS 272.3 packet capture (2026-11-21, recording-04, "warm and cozy"
# then Alvin). "I hope we'll always be good friends." gets his answer and nothing more. Asking him to look after the
# house gives the gift for the style chosen at the Construction Site (64606's item): Mushroom Floor Lamp, Crystal
# Chandelier or Aquarium Coral Floor Lamp (MapleStory Wiki, quest pages of both caretakers), the versions that "cannot
# be added to your collection" as GMS gave the lamp (2672002). Alvin's gift line was captured for cozy; the style's
# name in it as Amy's lines show (Antique Home, Eco-friendly Home). Hands in 64609: GMS completes [Home] Caretaker
# Amy (64609) here, not 64608, and 64608 when Amy is chosen (recording-05).
ALVIN = 9400921
BUILT_FOR_ME = 64606
HANDED_IN = 64609  # as GMS's capture
import time
from java.lang import System
from net.swordie.ms.client.character.home import Home
CARETAKER_RECORD = 500773
THEME_GIFTS = {"1": 2672002, "2": 2671001, "3": 2672012}  # 64606 item -> gift (MapleStory Wiki, see above)
THEME_NAMES = {"1": "Cozy Home", "2": "Antique Home", "3": "Eco-friendly Home"}  # as the caretakers say them

# Dialogue exactly as GMS sends it: NPC lines are box chat with param 0x25 and the portrait NPC as the inner speaker,
# the player's lines param 0x39. The texts carry GMS's own #face# and #b codes.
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


def ask(spaces):
    """The player's own box (param 0x39) as GMS sends it; Alvin's has two spaces after "future.", Amy's one."""
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x39)
    text = ("#bSo, I wanted to ask... I'd like to keep working with you on the house in the future." + spaces
            + "\r\n#b#L0# So... how would you like to help look after my house?#l\r\n#L1# I hope we'll always be "
            "good friends.#l\r\n#r(*You can only hire one caretaker at a time, and you can change them via the "
            "caretaker menu after hiring.)#l")
    return sm.sendNext(text)

def alvin(text):
    return npc_line(ALVIN, text)

theme = sm.getQRValue(BUILT_FOR_ME, "item")
gift = THEME_GIFTS.get(theme)
me("#bAlvin! ")
alvin("#face2##h0#, this place is looking bigger and better than ever! There's even a second floor! ")
me("#bYes, it's really nice! I'm really excited about decorating.")
if ask("  ") != 0:
    alvin("#face1#Of course, #h0#! Let me know whenever you need my help.")
elif gift is not None and not sm.canHold(gift, 1):
    sm.chat("Make room in your Use inventory first.")
else:
    alvin("#face2#This is the moment I've always dreamed of! Decorating and maintaining homes is my specialty. Just "
          "leave it to me! ")
    alvin("#face1#I look forward to working closely with you, #h0#!")
    if theme in THEME_NAMES:  # the style's name as Amy's line shows it (footage); captured for cozy
        alvin("#face1#This is a gift for you, #h0#. You said you want to decorate as %s so I've come prepared! "
              "There's also a special function in there, so brace yourself!" % THEME_NAMES[theme])
    if gift is not None:
        sm.giveItem(gift, 1)
    sm.completeQuestNoRewards(HANDED_IN)
    # the caretaker record GMS sets with the hand-in (500773, packet captures 2026-11-21: manager 1 Alvin, 0 Amy);
    # after it neither stands in their old spot (Home.spawnTemplateNpcs): the other one goes now
    sm.setQRValue(CARETAKER_RECORD, "managerHide=0;resetDate=%s;manager=1" % Home.recordTime(System.currentTimeMillis())[:8])
    sm.hideNpcByTemplateId(9400920, True, True)
    sm.showQuestCompleteEffect()
sm.dispose()
