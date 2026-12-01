# Perion Warning Post (1022110), the five signs of Maintaining Warning Signs (Evan 22530) on the North Rocky Mountain.
# Each sign is checked in order; record 22597 goes 1, 1;2, 1;2;3, 1;2;3;4, then 5, which Corporal Easy (1022007) checks
# (22530 Check.img: infoNumber 22597, infoex value 5). The flow and lines are GMS's (v95 script, as Kinoko has it); v95
# had four of the signs in the old Burnt Land maps, so each sign here lists the creatures its v271 map (Map.wz life)
# spawns. The second and fifth signs are the ones with wrong information, as in GMS; what they show before being
# corrected is the previous sign's creatures.
QUEST = 22597
SIGN = 1022110

# map: (sign number, creatures shown first, creatures after the check; None = the sign was already right)
SIGNS = {
    102020100: (1, "#r#o1110101##k", None),
    102020200: (2, "#r#o1110101##k", "#r#o1110101##k, #r#o1130100##k"),
    102020300: (3, "#r#o1130100##k, #r#o2130100##k", None),
    102020400: (4, "#r#o2130100##k, #r#o1130100##k", None),
    102020500: (5, "#r#o2130100##k", "#r#o1140100##k, #r#o1140130##k"),
}
LEFT = {1: "One #p1022107##k has been checked. Four more to go.",
        2: "Two #p1022107#s#k have been checked. Three more to go.",
        3: "Three #p1022107#s#k have been checked. Two more to go.",
        4: "Four #p1022107#s#k have been checked. One more to go."}


def sign_text(field, creatures, check):
    return "#b#m%d# Warning Sign#k\r\n\r\nCreatures: %s\r\nNotes: None\r\nCheck:%s" % (field, creatures, check)


def player(text, ok=True):
    sm.setPlayerAsSpeaker()
    if ok:
        sm.sendSayOkay(text)
    else:
        return sm.sendAskYesNo(text)


field = sm.getFieldID()
record = sm.getQRValue(QUEST) or ""
sign = SIGNS.get(field)
if not sm.hasQuest(22530) or record == "5" or sign is None:
    sm.sendSayOkay("Information regarding the creatures of the area is displayed.")
elif str(sign[0]) in record:
    player("#b(I've already reviewed this sign.)")
elif sign[0] > 1 and str(sign[0] - 1) not in record:
    player("#b(Hmm, it seems I missed a sign. I better go back.)")
else:
    number, shown, corrected = sign
    sm.sendNext(sign_text(field, shown, ""))
    if corrected is None:
        checked = player("#b(There's no incorrect information on the #m%d# Warning Sign.)" % field, False)
        if not checked:
            player("#b(I should probably check off that this sign is correct...)")
        else:
            sm.sendNext("#b(I'll just mark off that the #m%d# Warning Sign is correct and...)" % field)
    else:
        checked = player("#b(There appears to be some incorrect information on this Warning Sign.)", False)
        if not checked:
            player("#b(I should probably correct the misinformation on this Warning Sign...)")
        else:
            sm.sendNext("#b(I'll just correct the information on the #m%d# Warning Sign...)" % field)
    if checked:
        sm.setSpeakerID(SIGN)
        sm.sendSay(sign_text(field, corrected or shown, " #eO#k"))
        if not sm.hasQuest(QUEST):
            sm.startQuest(QUEST)
        # a plain record, the way the client reads Check.img infoex (as for 22598)
        sm.setPlayerAsSpeaker()
        if number < 5:
            sm.setQRValue(QUEST, ";".join(str(i) for i in range(1, number + 1)), False)
            sm.sendSay("#b" + LEFT[number])
        else:
            sm.setQRValue(QUEST, "5", False)
            sm.sendSay("All #b#p1022107#s#k have been checked. Let's report back to #b#p1022007##k.")
sm.dispose()
