# The house maps' exit (out00, script myHomeExit). GMS asks "Where to?" (footage 2026-11-20): the Town Square, or
# back where you came from. During [Home] A Tour of Town Square (64595) the square is the tour scene (871000012).
# GMS puts you at the tour map's "sp" portal (0, x -788: next to Alvin at -830 in GMS footage of the tour's start,
# 2026-11-21) and at the square's goHome portal (3, GMS 272.3 packet capture 2026-11-21, recording-03).
from net.swordie.ms.client.character.home import Home
TOUR = 64595
CARETAKERS_DONE = 64610
AMY_CHOSEN = 64608  # GMS completes 64608 when Amy takes the job, 64609 for Alvin
sm.resetParam()
if sm.hasQuestCompleted(CARETAKERS_DONE):
    # after the tutorial the caretaker asks (GMS 272.3 packet capture 2026-11-21, recording-05: Amy, box chat with
    # her portrait, param 0x24); Alvin's the same, with his portrait (not captured)
    sm.setBoxChat()
    sm.setParam(0x24)
    sm.setInnerOverrideSpeakerTemplateID(9400920 if sm.hasQuestCompleted(AMY_CHOSEN) else 9400921)
    answer = sm.sendNext("#face1#Where do you want to go?\r\n#L0# Move to town square#l\r\n#L9# Exit my home#l")
else:
    # GMS's box (packet capture 2026-11-21, recording-03): the player's own, param 0x18
    sm.setParam(0x18)
    answer = sm.sendNext("Where to?\r\n#L0# Move to town square#l\r\n#L9# Exit my home#l")
if answer == 0:
    if sm.hasQuest(TOUR) and sm.getQuestEx(TOUR, "enter") != "1":
        sm.warpInstanceOut(871000012, 0)
    else:
        sm.warpInstanceOut(871000000, 3)
elif answer == 9:
    sm.warpInstanceOut(Home.cameFrom(sm.getChr()), 0)
sm.dispose()
