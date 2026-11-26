# 2778 - Francois's Project
# Start script generated from Quest.wz/Say.img (dialogue as in the v232 client data).
# Requirements and rewards come from Quest.wz Check.img/Act.img via QuestData.
# NPC: Francois (1032002)
# The quest's end needs field set elinia_2778_ "kept": PygmyGrassInstanceHelper runs the 3 minutes in the Pygmy Grass
# Field (910100150) and records it; the quest is then handed in to Francois.
PYGMY_GRASS_FIELD = 910100150

sm.setSpeakerID(1032002)  # Francois
sm.sendNext("Actually...before we talk about the dolls, I require a favor. Nothing comes free, after all...especially when evil is involved. Will you do what I ask in return for the information you want?")
sm.startQuest(parentID)
if sm.hasQuest(parentID):
    sm.systemMessage("Look after the Pigmy for 3 minutes while it eats the Pygmy Grass.")
    sm.warpInstanceIn(PYGMY_GRASS_FIELD, 0)
sm.dispose()
