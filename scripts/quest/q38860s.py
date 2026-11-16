# 38860 [Heliseum] Alliance of Two Worlds - start (Edea). The meeting plays in the Conference Pavilion (enter_993167505), which hands the quest in.
execfile("scripts/quest/_heliseum_nova.py")

CONFERENCE_PAVILION = 993167505

edea("The reclamation of Heliseum has been completed, but our fight is just beginning. I'm not talking about Magnus escaping. Our true enemy is #rGerand Darmoor#k. ")
edea("I don't know why Gerand Darmoor wasn't involved in this matter. Maybe our situation is insignificant to someone who controls all of Grandis. ")
edea("Eventually we'll have to fight Gerand Darmoor. Considering his reach, I'm guessing that #rMaple World will also get involved#k.")
edea("What is Gerand Darmoor's goal? More land? Stronger control? Whatever it may be... I don't think it's strange that he covets a wider world after conquering Grandis. ")
edea("To prepare for the future, we, the #bNova, would like to form an alliance with the Maple Alliance#k. I'm planning to go there in person and share our intentions with them. I contacted them in advance, and they told me to go to the Conference Pavilion.")
if askEdea("Can you come with me?"):
    sm.startQuest(parentID)
    sm.warp(CONFERENCE_PAVILION)
sm.dispose()
