execfile("scripts/quest/_dialogue.py")
npcSpeaker(3001024)
response = sm.sendAskYesNo("Would you like to forfeit the battle and leave? ")

# sm.sendSay("Response was " + str(response) + "\r\rAnswer was " + str(answer))
if response:
    sm.warpInstanceOut(401060000)
