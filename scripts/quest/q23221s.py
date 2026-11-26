# 23221 - Calm Before the Storm, 4th job Demon Avenger
# 924020020 is the GMS fight map: da_JobChange4 spawns Inner Rage (9001058), whose death (die_innerRage) sends the
# player to Mastema (2151009) in the Resistance HQ (310010000) to hand it in.
sm.setSpeakerID(2151009) # Mastema
if sm.sendAskYesNo("Are you ready to face your rage?"):
    sm.startQuest(parentID)
    sm.warpInstanceIn(924020020, 0)
