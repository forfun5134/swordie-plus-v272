# Yokai Advance (874001100): Haruaki's shortcut to the Oda soldiers retreating from the Mushroom Shrine
# (65521 Yokai Advance). GMS ran it as an event minigame; its permanent version is a 50-soldier fight, then
# Haruaki's thanks and the princess's speech.
execfile("scripts/quest/_asura.py")

if chr.getFieldID() != YOKAI_ADVANCE:
    sm.dispose()
# ground: y -25 from x -1929 to past -450; the player enters at x -1535
oda_waves(-25, -1880, -500, SAKUNOS_CAMP, "Defeat the Oda soldiers and retrieve the Elements.")

if sm.hasQuest(YOKAI_ADVANCE_QUEST):
    sm.completeQuest(YOKAI_ADVANCE_QUEST)
for quest in ELEMENT_SIDE_QUESTS:
    if not sm.hasQuestCompleted(quest):
        sm.startQuestNoCheck(quest)
        sm.completeQuestNoRewards(quest)
say(HARUAKI, "It seems you've succeeded in defeating the Oda forces and retrieving the #bpower of the Five Elements#k. Good work.", True)
say(HARUAKI, "Their base's defenses should be greatly weakened now. We should begin planning an all-out assault.")
sm.warpInstanceOut(SPEECH_SCENE)
sm.dispose()
