# Item Burning Plus (Event List, Challenger World group, Participate): the Challenger gear, once per account
from net.swordie.ms.client.character.challenger import ItemBurningPlus

MAPLE_ADMINISTRATOR = 9010000
PARAM = 4
KEYWORD = "ItemBurning"
MIN_TEXT = 1
MAX_TEXT = 30
ONCE_ACCOUNT = ("#r\r\n * You can only proceed with the Item Burning Plus event once per account.\r\n"
                " * You cannot restart the event with a different character even if you delete the character you started the Item Burning Plus Event with.#k")
ONCE_LOGIN = ("#r\r\n * You can only proceed with the Item Burning Plus event once per login in this run.\r\n"
              " * You cannot restart the event with a different character even if you delete the character you started the Item Burning Plus Event with.#k")
# No refusal is on GMS v272: the client's own lines (StringPool 0x324c, 0x363a, 0x42d7, 0xb84) with the patch notes' requirements
CANNOT = "You cannot participate in the event.\r\n\r\n"
REFUSALS = {
    "PERIOD": "You cannot participate in the event right now.",
    "WORLD": CANNOT + "Item Burning Plus is available only in #bChallenger World#k.",
    "LEAP": CANNOT + "Item Burning Plus is unavailable for characters designated as #bQuanah World Leap#k.",
    "NEW_CHARACTER": CANNOT + "Item Burning Plus is available only to characters created during the event.",
    "NO_ROOM": "Please empty " + str(ItemBurningPlus.gearSlots()) + " Equip tab slot(s)",
    "NOT_ISSUED": "Your #bChallenger equipment#k could not be issued. Please try again.",
    "TEXT": "The text you entered does not match.\r\nFor security purposes, please enter the text exactly as shown.",
}


def once_notice():
    return ONCE_LOGIN if ItemBurningPlus.isPerRunLogin(chr) else ONCE_ACCOUNT


def refusal_message(name):
    if name == "ACCOUNT":
        return CANNOT + once_notice()
    if name == "LEVEL":
        return CANNOT + "Only #bLv. " + str(ItemBurningPlus.minLevel(chr)) + "+#k characters can participate."
    if name == "QUEST":
        quest_name = ItemBurningPlus.prerequisiteQuestName(chr)
        msg = CANNOT + "Only characters that have completed the #b'" + quest_name + "'#k quest can participate."
        hint = ItemBurningPlus.prerequisiteHint(chr)
        if hint:
            msg = msg + "\r\n\r\n" + hint
        return msg
    return REFUSALS[name]


sm.setSpeakerType(3)
sm.setParam(PARAM)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
refusal = ItemBurningPlus.refusal(chr)
if ItemBurningPlus.participating(chr):
    ItemBurningPlus.open(chr)
elif refusal is not None:
    sm.sendSayOkay(refusal_message(refusal.name()))
else:
    once = once_notice()
    min_level = ItemBurningPlus.minLevel(chr)
    sm.sendNext("Hello, #b#h0##k! How was your journey to Lv. " + str(min_level) + "?\r\n\r\nI'm sure it wasn't too difficult for you.")
    sm.sendSay("You haven't had any problems until now, but you're worried about future adventures? Don't worry! Now we're supporting level-ups to help heroes with their journeys!\r\nThe #e#rItem Burning Plus#n#k event is in progress!")
    sm.sendSay("By proceeding with #e#rItem Burning Plus#n#k, heroes starting new adventures can obtain #r#eChallenger Equipment#n#k.\r\n\r\nClick the #b11 missions#k given to you, and #blevel-up#k with #bChallenger Equipment#k!")
    if sm.sendAskYesNo("Would you like to get your Challenger equipment now and start this adventure?\r\n" + once):
        answer = sm.sendAskText("\r\nIf you are sure you want to start the Item Burning Plus event with the current character, please enter\r\n"
                                "'#r#eItemBurning#k#n' in the text box below.\r\n#r(Example) ItemBurning#k\r\n" + once
                                + "\r\n\r\n - #e#fs16#Current Character: #bLv. " + str(chr.getLevel()) + " #h0##n#k#fs12#\r\n\r\n",
                                "", MIN_TEXT, MAX_TEXT)
        if answer != KEYWORD:
            sm.sendSayOkay(REFUSALS["TEXT"])
        else:
            refusal = ItemBurningPlus.start(chr)
            if refusal is None:
                sm.sendNext("Your #bChallenger equipment#k has been issued.\r\n\r\nTry to clear all #b11 missions#k and enjoy the ride!\r\n\r\n"
                            "#r * Effects on Challenger equipment from the Fusion Anvil and Soul Enchanter will be removed upon equipment level-up.#k")
                sm.openUI(ItemBurningPlus.WINDOW)
            else:
                sm.sendSayOkay(refusal_message(refusal.name()))
