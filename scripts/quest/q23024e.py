# 23024 Revenge and Growth - end
execfile("scripts/quest/_edelstein_resistance.py")

BLACK_WINGS_REPORT = 4032738
WILD_HUNTER_2ND_JOB = 3310

if sm.hasItem(BLACK_WINGS_REPORT, 1) and chr.getJob() == 3300:
    line(BELLE, "#face0#So you have the #t4032737#. Ha! I knew I was right about you!", True)
    line(BELLE, "#face0#This mission was supposed to go to someone else but I had it re-assigned to you. That guy from the Black Wings was the one who attacked you in the past. ")
    line(BELLE, "#face0#I gave you the mission so you could take your revenge. Two birds with one stone, eh?")
    line(BELLE, "#face0#To be honest though, you completed the mission more easily than I expected. You've really developed your skills.")
    if confirm(BELLE, BELLE_RESISTANCE, "#face0#I originally thought it might be too soon, but you've proved me wrong. You're more than ready to advance. Time to step up your game as a Wild Hunter. Ready to ride?"):
        sm.completeQuest(parentID)
        sm.jobAdvance(WILD_HUNTER_2ND_JOB)
        line(BELLE, "#face0#I just okayed your Job Advancement! I've also upgraded your skills. Enjoy the thrill of the hunt!", True, BOX)
        line(BELLE, "#face0#I'll see you at the next lesson. Until then, keep up the good fight.", param=BOX)
        line(BELLE, "#face0#You know, there some training opportunities outside of Edelstein might find interesting. Getting in good practice can be hard here with the Black Wings breathing down our necks.", param=BOX)
        line(BELLE, "#face0#I heard from the grapevine there's some emergency going on in a place called #bRiena Strait#k. Think you're up for it? Helping out the people there could be good practice.", param=BOX)
        line(BELLE, "#face0#For now, focus on honing your skills. Gain as much as experience as you can.\r\n\r\n#r(* Accept the quest through the Quest icon (lightbulb) on the left side\r\nof your screen or through the Maple Guide.)", param=BOX)
else:
    sm.setSpeakerID(BELLE_RESISTANCE)
    sm.sendSayOkay("I still think you're missing the report.")
sm.dispose()
