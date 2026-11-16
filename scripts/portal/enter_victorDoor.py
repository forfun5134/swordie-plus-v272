# Tyrant's Castle: the door to Victor's Workshop (401051200), where Magnus's guardian Victor waits - the Guardians of
# Magnus daily (31732) needs him. Party (or solo) instance, like Velderoth's Sitting Room next door.
# [Heliseum] Breaking and Entering (38851): you only peek through the door; Melancholy Victor (38852) asks first.
execfile("scripts/quest/_dialogue.py")
DOOR_NPC = 3001025
BREAKING_AND_ENTERING = 38851
MELANCHOLY_VICTOR = 38852


enter = True
if sm.hasQuest(BREAKING_AND_ENTERING) and not sm.hasQuestCompleted(BREAKING_AND_ENTERING):
    enter = False
    for text in ("#b(I don't see Victor... Does that mean he IS dead?)", "#b(Let's check in with Edea.)"):
        npcSpeaker(DOOR_NPC, PLAYER_SPEAKS)
        sm.sendSay(text)
    setSpeaker(SPEAKER_BOX, 0, PLAYER_SPEAKS, 0)
    sm.sendSay("#r#e(You can't enter while the Workshop Breakthrough quest is in progress. Please complete the relevant quest and try again.)")
    sm.setQuestEx(BREAKING_AND_ENTERING, "door", "1")
elif sm.hasQuest(MELANCHOLY_VICTOR) and not sm.isComplete(MELANCHOLY_VICTOR):
    npcSpeaker(DOOR_NPC)
    enter = sm.sendSay("Enter Victor's Workshop?#b\n#b#L0#Enter#l\n#L1#Do not enter#l") == 0

if enter:
    if sm.getParty() is None:
        sm.createSoloParty()
    if not sm.isPartyLeader():
        sm.sendSayOkay("Please have your party leader enter if you wish to face Victor.")
    elif sm.checkParty():
        sm.warpInstanceIn(401051200, 0, True)
sm.dispose()
