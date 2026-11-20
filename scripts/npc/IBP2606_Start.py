# Item Burning Plus (Event List, Challenger World group, Participate): the Challenger gear, once per account
from net.swordie.ms.client.character.challenger import ItemBurningPlus

MAPLE_ADMINISTRATOR = 9010000
PARAM = 4
KEYWORD = "ItemBurning"
MIN_TEXT = 1
MAX_TEXT = 30
ONCE = ("#r\r\n * You can only proceed with the Item Burning Plus event once per account.\r\n"
        " * You cannot restart the event with a different character even if you delete the character you started the Item Burning Plus Event with.#k")

sm.setSpeakerType(3)
sm.setParam(PARAM)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if ItemBurningPlus.started(chr):
    ItemBurningPlus.open(chr)
elif ItemBurningPlus.canStart(chr):
    sm.sendNext("Hello, #b#h0##k! How was your journey to Lv. 200?\r\n\r\nI'm sure it wasn't too difficult for you.")
    sm.sendSay("You haven't had any problems until now, but you're worried about future adventures? Don't worry! Now we're supporting level-ups to help heroes with their journeys!\r\nThe #e#rItem Burning Plus#n#k event is in progress!")
    sm.sendSay("By proceeding with #e#rItem Burning Plus#n#k, heroes starting new adventures can obtain #r#eChallenger Equipment#n#k.\r\n\r\nClick the #b11 missions#k given to you, and #blevel-up#k with #bChallenger Equipment#k!")
    if sm.sendAskYesNo("Would you like to get your Challenger equipment now and start this adventure?\r\n" + ONCE):
        answer = sm.sendAskText("\r\nIf you are sure you want to start the Item Burning Plus event with the current character, please enter\r\n"
                                "'#r#eItemBurning#k#n' in the text box below.\r\n#r(Example) ItemBurning#k\r\n" + ONCE
                                + "\r\n\r\n - #e#fs16#Current Character: #bLv. " + str(chr.getLevel()) + " #h0##n#k#fs12#\r\n\r\n",
                                "", MIN_TEXT, MAX_TEXT)
        if answer != KEYWORD:
            sm.sendSayOkay("That is not the right text. Please try again.")
        elif ItemBurningPlus.start(chr):
            sm.sendNext("Your #bChallenger equipment#k has been issued.\r\n\r\nTry to clear all #b11 missions#k and enjoy the ride!\r\n\r\n"
                        "#r * Effects on Challenger equipment from the Fusion Anvil and Soul Enchanter will be removed upon equipment level-up.#k")
            sm.openUI(ItemBurningPlus.WINDOW)
        else:
            sm.sendSayOkay("Your Challenger equipment could not be issued.\r\nPlease make room in your Equip inventory and try again.")
else:
    sm.sendSayOkay("Only #bLv. 200+#k characters created in a #bChallenger World#k\r\nthat have completed the #b'A Greater Power'#k quest can start\r\nItem Burning Plus.")
