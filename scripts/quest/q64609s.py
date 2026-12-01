# 64609 [Home] Caretaker Amy (start, Amy): GMS 272.3 packet capture (2026-11-21, recording-04): her lines and her
# answer to "I hope we'll always be good friends.". Taking the job from a second capture (recording-05, antique) and
# footage (eco-friendly): her lines, the style's name in her gift line, the gift (Crystal Chandelier 2671001 for
# antique, as the Wiki's list) and the hand-in of 64608 (GMS completes 64609 when Alvin is chosen).
AMY = 9400920
BUILT_FOR_ME = 64606
HANDED_IN = 64608  # as GMS's capture (recording-05)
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

def amy(text):
    return npc_line(AMY, text)

theme = sm.getQRValue(BUILT_FOR_ME, "item")
gift = THEME_GIFTS.get(theme)
me("#bAmy! ")
amy("#face2##h0#! You came by to thank me, and slip me a few thousand Mesos to show your appreciation? Aww, you're so "
    "sweet! ")
me("#bThat's right. Thank you for guiding me here. ")
if ask(" ") != 0:
    amy("#face1#Hey, there's no need to worry about that. I was going to visit you every day anyway! ")
elif gift is not None and not sm.canHold(gift, 1):
    sm.chat("Make room in your Use inventory first.")
else:
    amy("#face1#What, like a caretaker? Me? Hmm... It does sound fun, assuming I can set my salary! ")
    amy("#face2#All right, I'll do it! I accept your offer, #h0#.")
    if theme in THEME_NAMES:
        amy("#face1#Oh, and this is a gift for you, #h0#! You said you want to decorate as %s so I've got something "
            "that should help. There's also a really nice function built-in, so be prepared to be amazed! "
            % THEME_NAMES[theme])
    if gift is not None:
        sm.giveItem(gift, 1)
    sm.completeQuestNoRewards(HANDED_IN)
    # the caretaker record GMS sets with the hand-in (500773, packet captures 2026-11-21: manager 1 Alvin, 0 Amy);
    # after it neither stands in their old spot (Home.spawnTemplateNpcs): the other one goes now
    sm.setQRValue(CARETAKER_RECORD, "managerStatRevamp=1;managerHide=0;resetDate=%s;manager=0"
                  % Home.recordTime(System.currentTimeMillis())[:8])
    sm.hideNpcByTemplateId(9400921, True, True)
    sm.showQuestCompleteEffect()
sm.dispose()
