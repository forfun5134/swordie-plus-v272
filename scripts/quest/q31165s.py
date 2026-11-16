# [Silent Crusade] A Crack In Time - start
execfile("scripts/quest/_silent_crusade.py")

boxYou("#bThere's a crack here too.")
boxSay(BASTILLE_TIME_LANE, "Yes. This crack must be a passage to the past. If it's the Temple of Time... No, I shouldn't waste energy thinking about it.")
boxSay(BASTILLE_TIME_LANE, "They say you have to enter the lion's den if you want to catch a lion. Maybe you should just enter the Crack in Time...")
if boxAsk(BASTILLE_TIME_LANE, "Lora and Starling are already preparing for this new mission. Are you ready?"):
    boxSay(BASTILLE_TIME_LANE, "Enter the crack. If you find Arkarium inside... be careful. Take the portal to the right and watch your back.")
    sm.startQuest(parentID)
sm.dispose()
