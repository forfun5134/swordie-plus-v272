# Tyrant's Castle 3rd Floor (993167660) cleared for [Heliseum] Velderoth the Traitor (38857): Velderoth fled; back to
# Edea in the Downtown Black Market. The Counterattack (38856) floor goes on from its enter script.
BLACK_MARKET = 401040000
VELDEROTH_QUEST = 38857

if chr.getInstance() is not None and sm.hasQuest(VELDEROTH_QUEST) and not sm.isComplete(VELDEROTH_QUEST):
    sm.chatScript("Velderoth fled. Report to Edea in the Downtown Black Market.")
    sm.invokeAfterDelay(3000, "warpInstanceOut", BLACK_MARKET, 0)
sm.dispose()
