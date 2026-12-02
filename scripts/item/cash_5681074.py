# Artifact Booster: Normal Mission Artifact EXP +100% in this world for 4 weekly resets (up to 52 weeks)
sm.setSpeakerID(9010106)
result = sm.useArtifactBooster()
if result == "APPLIED":
    sm.consumeItem()
    sm.sendSayOkay("The Artifact Booster is active. Normal Artifact Missions give 100% more Artifact EXP in this world for the next 4 weekly resets.")
elif result == "NO_ARTIFACT":
    sm.sendSayOkay("Please complete the <[Legion] Artifact of Mysterious Power> quest.")
elif result == "LEVEL_TOO_HIGH":
    sm.sendSayOkay("The Artifact Booster can only be used below Artifact Level 60.")
elif result == "AT_MAXIMUM":
    sm.sendSayOkay("The Artifact Booster can't be extended past 52 weeks.")
elif result == "RESET_TIME":
    sm.sendSayOkay("The Artifact Booster can't be used between 11:30 and 11:59 PM on Wednesdays.")
else:
    sm.sendSayOkay("The Artifact Booster couldn't be used right now. Please try again.")
