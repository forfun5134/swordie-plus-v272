# Hyper Burning MAX's gift window (Event List): the guide, the creation support gift, a level's menu, take all
from net.swordie.ms.client.character import BurningGifts

MAPLE_ADMINISTRATOR = 9010000
PARAM = 4

# only BurningGifts starts this, with action and gift; started bare it just closes
try:
    action
except NameError:
    action = gift = None

sm.setSpeakerType(3)
sm.setParam(PARAM)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if action == "guide":
    sm.sendNext("#r#eHyper Burning MAX characters#n#k have #r#eunlimited potential#n#k and can receive #b#e4 extra levels#n#k every time they level up, to #b#eLv. 260#n#k.")
    sm.sendPrev("Just by creating the character, you can receive #b#ecreation support rewards#n#k, as well as #b#evarious rewards based on your level#n#k.\r\nThe #b#e#s80000936# Hyper Burning MAX skill#k#n gives stats that will help you grow stronger.\r\n\r\n#r* The Hyper Burning MAX skill expires on " + BurningGifts.endText(chr) + ", but will be replaced by the Beyond Burning skill if this character is designated as such.")
elif action == "support":
    sm.sendNext("Hello, #b#e#h0##n#k!\r\nI've met many warriors,\r\nbut among all of them,\r\nI see the potential for #r#eunlimited growth#n#k is especially strong in you.")
    if sm.sendAskYesNo("In order to help with your #r#eunlimited growth#n#k,\r\nI prepared a #b#especial gift#n#k.\r\nDo you want it now?\r\n"):
        if BurningGifts.claimSupport(chr):
            sm.sendSayOkay("You should have your gifts now. Make sure you know how they work before you use them.\r\nGood luck on your unlimited growth!")
        else:
            sm.sendSayOkay("Your inventory is full. Please make room in the item tabs before claiming the gift.")
elif action == "level":
    menu = BurningGifts.menu(chr, gift)
    state = "unreadable"
    if menu != BurningGifts.UNREADABLE:
        slot = sm.sendNext(menu)
        state = BurningGifts.state(chr, gift, slot)
    if state == "unreadable":
        sm.sendSayOkay(BurningGifts.UNREADABLE)
    elif state == "needs":
        sm.sendSayOkay("To claim this reward, you must complete\r\nyour #b#e5th Job Advancement#n#k quest and the #b#eA Greater Power#n#k quest.")
    elif state == "obtained":
        sm.sendSayOkay("You have already received this reward.")
    elif state == "ok" and sm.sendAskYesNo(BurningGifts.claimText(chr, gift, slot)):
        if not BurningGifts.claim(chr, gift, slot):
            sm.sendSayOkay("Your inventory is full. Please make room in the item tabs before claiming the gift.")
elif action == "all":
    text = BurningGifts.claimAllText(chr)
    if text == BurningGifts.UNREADABLE:
        sm.sendSayOkay(text)
    elif text is not None and sm.sendAskYesNo(text):
        if BurningGifts.claimAll(chr):
            sm.sendSayOkay("You have received all rewards currently available.\r\nPlease check your inventory.")
        else:
            sm.sendSayOkay("Your inventory is full. Please make room in the item tabs before claiming the gifts.")
sm.dispose()
