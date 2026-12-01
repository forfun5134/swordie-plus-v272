# The house maps' onUserEnter (871100000-871100039): the Home's actors (Home.onUserEnter).
# Test options, any of: "yx" sends furniture GridPosition as (y, x) instead of Pos as written (x, y);
# "nofieldstate", "nocontroller", "nofurniture" leave those actors out; "simulated" sends the owner's controller as
# simulated instead of autonomous; "usercontroller" creates the user's AUserController first.
# "delay=N" waits N ms after the field loads (default none, as GMS); "userchannel" sends the controller on the user's actor
# channel instead of the field's; "ctrl=20+22" sends only those controller properties (20 TemplateID,
# 22 pFieldState, 23-25 the lists), "ctrl=" none; "fs=20+26" the same for the field state (20 ObjectStateList,
# 26 CharacterName); "emptylist" sends the house parts list empty; "ol=N" / "cn=N" write the parts list / owner
# name at slot N instead; "cshift=N" / "fshift=N" write the controller / furniture properties N slots higher.
# "frefs" adds the furniture's references to the controller and field state (slots 28, 29).
# Edit, then !rs and re-enter the house.
sm.enterHome("")
# The housewarming guests stay after [Home] A Happy Housewarming (64601, q64601s) until you've thanked them (64602
# Miranda, 64603 Ethan, 64604 Kenneth); GMS keeps them for the visit itself. When you leave before thanking them all,
# they are put back where the party had them (not captured), so the quests can still be done.
if sm.hasQuestCompleted(64601) and not sm.hasQuestCompleted(64604):
    for quest, npc, x, flip in ((64603, 9400923, -160, True), (64604, 9400922, -60, False),
                                (64602, 9400924, -10, False), (64604, 9400935, 40, False)):
        if not sm.hasQuestCompleted(quest) and sm.getNpcObjectIdByTemplateId(npc) == 0:
            sm.spawnNpcGetObjectId(npc, x, 100, flip, 0, 3)  # the house floor (foothold 3)

# The caretaker's greeting as you enter your own Home (GMS 272.3 packet captures 2026-11-22): sent right after the
# Caretaker spot's summon, one box-chat line with the caretaker as the inner portrait (param 0x25, Next). One line per
# caretaker was captured (whether GMS rotates greetings isn't known). Hiding the caretaker (Call Caretaker) only hides
# them from view; they still greet you (GMS, 2026-11-22).
from net.swordie.ms.client.character.home import Home
GREETINGS = {9400920: "#face1#Where have you been? I was bored here, all by myself!",
             9400921: "#face1#How do you like it? Great home, yeah?"}
caretaker = Home.caretakerOf(chr)
if Home.canManageCaretaker(chr) and caretaker in GREETINGS:
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x25)
    sm.setInnerOverrideSpeakerTemplateID(caretaker)
    sm.sendNext(GREETINGS[caretaker])
