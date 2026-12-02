from net.swordie.ms.client.character.items import SetBoxes

ITEM = 2630782
ITEM_REQ = 1
ARCANE = list(SetBoxes.setWeapons("Arcane Umbra"))
if ARCANE:
    sm.removeEscapeButton()
    sm.setPlayerAsSpeaker()
    sm.flipDialogue()

    dialog = "Please choose your Arcane weapon:\r\n"
    for i in range(len(ARCANE)):
        dialog += "#L%d##b#e #i%s#\t#z%s##n#k\r\n" % (i, ARCANE[i], ARCANE[i])
    dialog += "#L99##kNever mind."
    selection = sm.sendNext(dialog)
    if 0 <= selection < len(ARCANE):
        if not sm.hasItem(ITEM,ITEM_REQ):
            req = "You need at least #r%s #i%s# #b#e#z%s##n#k" % (ITEM_REQ,ITEM,ITEM)
            sm.sendNext(req)
            #sm.dispose()
        elif sm.hasItem(ITEM,ITEM_REQ):
            if sm.getEmptyInventorySlots(1)>= 1:
                sm.giveItem(ARCANE[selection], 1)
                sm.consumeItem(ITEM,ITEM_REQ)
            else:
                sm.sendSayOkay("Please make more space in your EQUIP inventory.")
                #sm.dispose()
else:
    sm.sendSayOkay("This box can't be opened right now.")
