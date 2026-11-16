# Shady Beach Entrance (1082102) | Gold Beach : Hardwave Beach
SHADY_BEACH = 120041900
PREREQUISITE_QUEST = 2974

sm.setSpeakerType(4)
if sm.sendAskYesNo("Enter Shady Beach? It could be dangerous."):
    if sm.hasQuestCompleted(PREREQUISITE_QUEST):
        sm.warp(SHADY_BEACH, 2)
    else:
        sm.sendSayOkay("You're not ready for Shady Beach. You have not completed the prerequisite quest.")
sm.dispose()
